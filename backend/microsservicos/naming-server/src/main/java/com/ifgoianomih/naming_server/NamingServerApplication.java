package com.ifgoianomih.naming_server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

/**
 * Servidor de nomes do Projeto CPR (Aula 11).
 *
 * Cada microsservico se registra aqui pelo nome (spring.application.name)
 * ao subir. Assim ninguem precisa saber em que porta o outro esta rodando:
 * o Feign e o API Gateway perguntam ao Eureka "onde esta o pessoa-service?"
 * e recebem a lista de instancias vivas.
 *
 * Responde a pergunta do enunciado: "como um servico identifica outro?".
 *
 * Painel: http://localhost:9000/
 */
@SpringBootApplication
@EnableEurekaServer
public class NamingServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(NamingServerApplication.class, args);
    }
}
