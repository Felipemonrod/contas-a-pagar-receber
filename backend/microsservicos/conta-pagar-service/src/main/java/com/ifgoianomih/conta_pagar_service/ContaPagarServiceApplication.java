package com.ifgoianomih.conta_pagar_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * Microsservico de contas a pagar: titulos, quitacao e despesas previstas.
 *
 * Depende de dois servicos, consultados por REST (Feign) antes de gravar:
 *  - pessoa-service: RN04, so fornecedor recebe conta a pagar;
 *  - plano-conta-service: RN01, so categoria analitica recebe rateio.
 */
@SpringBootApplication
@EnableFeignClients
public class ContaPagarServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ContaPagarServiceApplication.class, args);
    }
}
