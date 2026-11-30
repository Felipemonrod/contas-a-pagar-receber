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
        comId.getResponse().getHeaders().set(CABECALHO, id);

        return chain.filter(comId);
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
