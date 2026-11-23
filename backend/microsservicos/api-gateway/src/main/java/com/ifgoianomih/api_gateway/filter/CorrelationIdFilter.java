package com.ifgoianomih.api_gateway.filter;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

/**
 * Identificador de correlacao: responde a pergunta do enunciado
 * "como acompanhar uma requisicao que percorre varios servicos?".
 *
 * Toda requisicao que entra pelo gateway recebe um id (um UUID). O id vai
 * no cabecalho X-Correlation-Id para o servico de destino, que o escreve no
 * proprio log e o repassa nas chamadas Feign que fizer. Assim, procurando o
 * mesmo id nos logs do gateway, do conta-pagar-service e do pessoa-service,
 * da para reconstruir o caminho completo de uma requisicao.
 *
 * Se o cliente ja mandou um id, ele e mantido.
 */
@Component
public class CorrelationIdFilter implements GlobalFilter, Ordered {

    public static final String CABECALHO = "X-Correlation-Id";

    private static final Logger logger = LoggerFactory.getLogger(CorrelationIdFilter.class);

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String recebido = exchange.getRequest().getHeaders().getFirst(CABECALHO);
        String id = (recebido == null || recebido.isBlank()) ? UUID.randomUUID().toString() : recebido;

        logger.info("[{}] {} {}", id, exchange.getRequest().getMethod(), exchange.getRequest().getURI().getPath());

        ServerWebExchange comId = exchange.mutate()
                .request(r -> r.header(CABECALHO, id))
                .build();
        // Devolve o id tambem na resposta, para quem testa pelo Postman
        comId.getResponse().getHeaders().set(CABECALHO, id);

        return chain.filter(comId);
    }

    /** Roda antes dos demais filtros, para que todos ja vejam o id. */
    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
