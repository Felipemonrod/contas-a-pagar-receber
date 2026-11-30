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

    public PessoaResponse pessoaIndisponivel(Long id, CallNotPermittedException ex) {
        logger.warn("Circuito do pessoa-service ABERTO - chamada bloqueada");
        throw new ServicoIndisponivelException(
                "O servico de pessoas esta temporariamente indisponivel. Tente novamente em alguns segundos.");
    }

    public PessoaResponse pessoaIndisponivel(Long id, Exception ex) {
        if (ex instanceof RecursoNaoEncontradoException naoEncontrada) {
            throw naoEncontrada;
        }
        logger.warn("Falha ao consultar o pessoa-service: {}", ex.toString());
        throw new ServicoIndisponivelException(
                "Nao foi possivel consultar o servico de pessoas. Tente novamente em alguns segundos.");
    }
}
