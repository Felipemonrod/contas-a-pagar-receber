package com.ifgoianomih.conta_receber_service.integracao;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.ifgoianomih.conta_receber_service.proxy.PlanoContaProxy;
import com.ifgoianomih.conta_receber_service.response.PlanoContaResponse;
import com.ifgoianomih.conta_receber_service.shared.exception.RecursoNaoEncontradoException;
import com.ifgoianomih.conta_receber_service.shared.exception.ServicoIndisponivelException;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;

/**
 * Consulta ao plano-conta-service protegida contra falhas.
 * Mesmo comportamento da PessoaIntegracao.
 */
@Service
public class PlanoContaIntegracao {

    private static final Logger logger = LoggerFactory.getLogger(PlanoContaIntegracao.class);

    private final PlanoContaProxy proxy;

    public PlanoContaIntegracao(PlanoContaProxy proxy) {
        this.proxy = proxy;
    }

    @Retry(name = "plano-conta-service", fallbackMethod = "categoriaIndisponivel")
    @CircuitBreaker(name = "plano-conta-service")
    public PlanoContaResponse buscar(Long id) {
        logger.info("Consultando a categoria {} no plano-conta-service", id);
        try {
            return proxy.buscar(id);
        } catch (FeignException.NotFound ex) {
            throw new RecursoNaoEncontradoException("Categoria", id);
        }
    }

    public PlanoContaResponse categoriaIndisponivel(Long id, CallNotPermittedException ex) {
        logger.warn("Circuito do plano-conta-service ABERTO - chamada bloqueada");
        throw new ServicoIndisponivelException(
                "O servico de plano de contas esta temporariamente indisponivel. Tente novamente em alguns segundos.");
    }

    public PlanoContaResponse categoriaIndisponivel(Long id, Exception ex) {
        if (ex instanceof RecursoNaoEncontradoException naoEncontrada) {
            throw naoEncontrada;
        }
        logger.warn("Falha ao consultar o plano-conta-service: {}", ex.toString());
        throw new ServicoIndisponivelException(
                "Nao foi possivel consultar o servico de plano de contas. Tente novamente em alguns segundos.");
    }
}
