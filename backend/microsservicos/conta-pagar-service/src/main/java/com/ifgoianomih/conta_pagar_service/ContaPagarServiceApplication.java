package com.ifgoianomih.conta_pagar_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class ContaPagarServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ContaPagarServiceApplication.class, args);
    }
}
