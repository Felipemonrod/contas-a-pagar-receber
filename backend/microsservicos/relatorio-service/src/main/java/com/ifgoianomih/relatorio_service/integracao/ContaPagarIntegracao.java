package com.ifgoianomih.relatorio_service.integracao;

import java.time.LocalDate;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.ifgoianomih.relatorio_service.proxy.ContaPagarProxy;
import com.ifgoianomih.relatorio_service.response.TituloResponse;
import com.ifgoianomih.relatorio_service.shared.exception.ServicoIndisponivelException;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;

@Service
public class ContaPagarIntegracao {

    public static final String MENSAGEM_INDISPONIVEL =
            "Nao foi possivel consultar o servico de contas a pagar (conta-pagar-service). "
            + "O relatorio nao foi gerado para nao exibir dados incompletos. Tente novamente em alguns segundos.";

    private static final Logger logger = LoggerFactory.getLogger(ContaPagarIntegracao.class);

    private final ContaPagarProxy proxy;

    public ContaPagarIntegracao(ContaPagarProxy proxy) {
        this.proxy = proxy;
    }

    @Retry(name = "conta-pagar-service", fallbackMethod = "contaPagarIndisponivel")
    @CircuitBreaker(name = "conta-pagar-service")
    public List<TituloResponse> listar(LocalDate de, LocalDate ate) {
        logger.info("Consultando titulos a pagar no conta-pagar-service (de={}, ate={})", de, ate);
        return proxy.listar(de, ate);
    }

    public List<TituloResponse> contaPagarIndisponivel(LocalDate de, LocalDate ate, CallNotPermittedException ex) {
        logger.warn("Circuito do conta-pagar-service ABERTO - chamada bloqueada");
        throw new ServicoIndisponivelException(MENSAGEM_INDISPONIVEL);
    }

    public List<TituloResponse> contaPagarIndisponivel(LocalDate de, LocalDate ate, Exception ex) {
        logger.warn("Falha ao consultar o conta-pagar-service: {}", ex.toString());
        throw new ServicoIndisponivelException(MENSAGEM_INDISPONIVEL);
    }
}
