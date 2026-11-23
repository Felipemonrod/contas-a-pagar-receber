package com.ifgoianomih.api_gateway.configuration;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Rotas do gateway, no mesmo formato da Aula 12.
 *
 * Cada rota diz: "toda requisicao cujo caminho comeca com X vai para o
 * servico Y". O esquema lb:// pede ao Eureka a lista de instancias do
 * servico e distribui as chamadas entre elas (balanceamento de carga).
 *
 * Os caminhos /api/... sao exatamente os mesmos do monolito. Por isso o
 * front-end e a colecao do Postman so precisam trocar a porta 8080 pela
 * 9500 - nenhuma URL muda.
 */
@Configuration
public class ApiGatewayConfiguration {

    @Bean
    public RouteLocator gatewayRouter(RouteLocatorBuilder builder) {
        return builder.routes()
                // Pessoas: clientes e fornecedores
                .route(p -> p.path("/api/pessoas/**")
                        .uri("lb://pessoa-service"))

                // Categorias financeiras e lancamentos contabeis
                .route(p -> p.path("/api/plano-contas/**", "/api/lancamentos/**")
                        .uri("lb://plano-conta-service"))

                // Contas a pagar e despesas previstas
                .route(p -> p.path("/api/contas-pagar/**", "/api/despesas/**")
                        .uri("lb://conta-pagar-service"))

                // Contas a receber, cheques, bancos e cartorios
                .route(p -> p.path("/api/contas-receber/**", "/api/cheques/**",
                                "/api/bancos/**", "/api/agencias/**", "/api/contas-correntes/**",
                                "/api/cartorios/**", "/api/remessas-cartorio/**")
                        .uri("lb://conta-receber-service"))

                // Relatorios financeiros
                .route(p -> p.path("/api/relatorios/**")
                        .uri("lb://relatorio-service"))
                .build();
    }
}
