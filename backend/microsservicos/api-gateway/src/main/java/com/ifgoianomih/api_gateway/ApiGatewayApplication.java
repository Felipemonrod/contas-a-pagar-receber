package com.ifgoianomih.api_gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * API Gateway do Projeto CPR (Aulas 11 e 12).
 *
 * E o unico endereco que o front-end e o Postman precisam conhecer
 * (http://localhost:9500). O gateway descobre no Eureka onde cada
 * microsservico esta e repassa a requisicao, balanceando a carga quando
 * houver mais de uma instancia do mesmo servico.
 */
@SpringBootApplication
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
