package com.ifgoianomih.relatorio_service.integracao;

import java.time.LocalDate;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.ifgoianomih.relatorio_service.proxy.ContaReceberProxy;
import com.ifgoianomih.relatorio_service.response.TituloResponse;
import com.ifgoianomih.relatorio_service.shared.exception.ServicoIndisponivelException;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;

@Service
public class ContaReceberIntegracao {

    public static final String MENSAGEM_INDISPONIVEL =
            "Nao foi possivel consultar o servico de contas a receber (conta-receber-service). "
            + "O relatorio nao foi gerado para nao exibir dados incompletos. Tente novamente em alguns segundos.";

    private static final Logger logger = LoggerFactory.getLogger(ContaReceberIntegracao.class);

    private final ContaReceberProxy proxy;

    public ContaReceberIntegracao(ContaReceberProxy proxy) {
        this.proxy = proxy;
    }

    @Retry(name = "conta-receber-service", fallbackMethod = "contaReceberIndisponivel")
    @CircuitBreaker(name = "conta-receber-service")
    public List<TituloResponse> listar(LocalDate de, LocalDate ate) {
        logger.info("Consultando titulos a receber no conta-receber-service (de={}, ate={})", de, ate);
        return proxy.listar(de, ate);
    }

    public List<TituloResponse> contaReceberIndisponivel(LocalDate de, LocalDate ate, CallNotPermittedException ex) {
        logger.warn("Circuito do conta-receber-service ABERTO - chamada bloqueada");
        throw new ServicoIndisponivelException(MENSAGEM_INDISPONIVEL);
    }

    public List<TituloResponse> contaReceberIndisponivel(LocalDate de, LocalDate ate, Exception ex) {
        logger.warn("Falha ao consultar o conta-receber-service: {}", ex.toString());
        throw new ServicoIndisponivelException(MENSAGEM_INDISPONIVEL);
    }
}
