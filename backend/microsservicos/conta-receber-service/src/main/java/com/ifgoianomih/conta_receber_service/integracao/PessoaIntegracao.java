package com.ifgoianomih.conta_receber_service.integracao;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.ifgoianomih.conta_receber_service.proxy.PessoaProxy;
import com.ifgoianomih.conta_receber_service.response.PessoaResponse;
import com.ifgoianomih.conta_receber_service.shared.exception.RecursoNaoEncontradoException;
import com.ifgoianomih.conta_receber_service.shared.exception.ServicoIndisponivelException;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;

/**
 * Consulta ao pessoa-service protegida contra falhas (Aula 12).
 *
 * Fica numa classe separada do ContaReceberService de proposito: as
 * anotacoes do Resilience4j funcionam por proxy, e uma chamada interna
 * (this.metodo()) nao passaria por ele.
 *
 * O que acontece em cada situacao:
 *  - pessoa existe: devolve os dados;
 *  - pessoa nao existe (404): RecursoNaoEncontradoException -> 404. Nao
 *    e falha de comunicacao, entao nao conta para o circuito nem repete;
 *  - falha passageira (rede, timeout): o Retry repete ate 3 vezes;
 *  - pessoa-service fora do ar: esgotadas as tentativas, o fallback
 *    responde 503 com uma mensagem clara, em vez de um erro 500;
 *  - muitas falhas seguidas: o Circuit Breaker abre e as proximas
 *    chamadas nem saem daqui, falham na hora (CallNotPermittedException),
 *    poupando o servico que ja esta com problema.
 */
@Service
public class PessoaIntegracao {

    private static final Logger logger = LoggerFactory.getLogger(PessoaIntegracao.class);

    private final PessoaProxy proxy;

    public PessoaIntegracao(PessoaProxy proxy) {
        this.proxy = proxy;
    }

    @Retry(name = "pessoa-service", fallbackMethod = "pessoaIndisponivel")
    @CircuitBreaker(name = "pessoa-service")
    public PessoaResponse buscar(Long id) {
        logger.info("Consultando a pessoa {} no pessoa-service", id);
        try {
            return proxy.buscar(id);
        } catch (FeignException.NotFound ex) {
            throw new RecursoNaoEncontradoException("Pessoa", id);
        }
    }

    /** Fallback quando o circuito esta aberto: nem chegou a chamar. */
    public PessoaResponse pessoaIndisponivel(Long id, CallNotPermittedException ex) {
        logger.warn("Circuito do pessoa-service ABERTO - chamada bloqueada");
        throw new ServicoIndisponivelException(
                "O servico de pessoas esta temporariamente indisponivel. Tente novamente em alguns segundos.");
    }

    /** Fallback para as demais falhas, depois de esgotadas as tentativas. */
    public PessoaResponse pessoaIndisponivel(Long id, Exception ex) {
        // Pessoa inexistente nao e falha do servico: devolve o 404 original.
        if (ex instanceof RecursoNaoEncontradoException naoEncontrada) {
            throw naoEncontrada;
        }
        logger.warn("Falha ao consultar o pessoa-service: {}", ex.toString());
        throw new ServicoIndisponivelException(
                "Nao foi possivel consultar o servico de pessoas. Tente novamente em alguns segundos.");
    }
}
