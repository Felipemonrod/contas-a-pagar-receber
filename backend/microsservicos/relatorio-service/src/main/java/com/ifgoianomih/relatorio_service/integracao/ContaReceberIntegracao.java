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

/**
 * Consulta ao conta-receber-service protegida contra falhas (Aula 12).
 *
 * Fica numa classe separada do RelatorioService de proposito: as
 * anotacoes do Resilience4j funcionam por proxy, e uma chamada interna
 * (this.metodo()) nao passaria por ele.
 *
 *  - falha passageira (rede, timeout): o Retry repete ate 3 vezes;
 *  - servico fora do ar: esgotadas as tentativas, o fallback lanca
 *    ServicoIndisponivelException (-> 503 com mensagem clara);
 *  - muitas falhas seguidas: o Circuit Breaker abre e as proximas chamadas
 *    falham na hora (CallNotPermittedException), sem esperar timeout.
 *
 * DECISAO: o fallback NAO devolve lista vazia. Em outros servicos um
 * fallback com valor padrao pode fazer sentido, mas aqui um relatorio
 * montado so com os titulos a pagar (e zero a receber) pareceria correto e
 * mostraria um saldo falso. Um relatorio com metade dos dados e enganoso;
 * e melhor responder 503 dizendo qual servico esta fora.
 */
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

    /** Titulos a receber com vencimento no periodo; sem datas, todos. */
    @Retry(name = "conta-receber-service", fallbackMethod = "contaReceberIndisponivel")
    @CircuitBreaker(name = "conta-receber-service")
    public List<TituloResponse> listar(LocalDate de, LocalDate ate) {
        logger.info("Consultando titulos a receber no conta-receber-service (de={}, ate={})", de, ate);
        return proxy.listar(de, ate);
    }

    /** Fallback quando o circuito esta aberto: nem chegou a chamar. */
    public List<TituloResponse> contaReceberIndisponivel(LocalDate de, LocalDate ate, CallNotPermittedException ex) {
        logger.warn("Circuito do conta-receber-service ABERTO - chamada bloqueada");
        throw new ServicoIndisponivelException(MENSAGEM_INDISPONIVEL);
    }

    /** Fallback para as demais falhas, depois de esgotadas as tentativas. */
    public List<TituloResponse> contaReceberIndisponivel(LocalDate de, LocalDate ate, Exception ex) {
        logger.warn("Falha ao consultar o conta-receber-service: {}", ex.toString());
        throw new ServicoIndisponivelException(MENSAGEM_INDISPONIVEL);
    }
}
