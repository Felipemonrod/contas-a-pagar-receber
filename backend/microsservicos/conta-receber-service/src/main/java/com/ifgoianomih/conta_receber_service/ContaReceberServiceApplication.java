package com.ifgoianomih.conta_receber_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class ContaReceberServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ContaReceberServiceApplication.class, args);
    }
}
