package com.ifgoianomih.api_gateway.configuration;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ApiGatewayConfiguration {

    @Bean
    public RouteLocator gatewayRouter(RouteLocatorBuilder builder) {
        return builder.routes()
                .route(p -> p.path("/api/pessoas/**")
                        .uri("lb://pessoa-service"))

                .route(p -> p.path("/api/plano-contas/**", "/api/lancamentos/**")
                        .uri("lb://plano-conta-service"))

                .route(p -> p.path("/api/contas-pagar/**", "/api/despesas/**")
                        .uri("lb://conta-pagar-service"))

                .route(p -> p.path("/api/contas-receber/**", "/api/cheques/**",
                                "/api/bancos/**", "/api/agencias/**", "/api/contas-correntes/**",
                                "/api/cartorios/**", "/api/remessas-cartorio/**")
                        .uri("lb://conta-receber-service"))

                .route(p -> p.path("/api/relatorios/**")
                        .uri("lb://relatorio-service"))
                .build();
    }
}
