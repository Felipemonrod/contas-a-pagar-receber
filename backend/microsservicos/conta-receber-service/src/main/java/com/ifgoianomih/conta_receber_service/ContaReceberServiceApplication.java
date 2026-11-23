package com.ifgoianomih.conta_receber_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * Microsservico de contas a receber: titulos, recebimento, cheques
 * pre-datados, cadastro bancario (banco, agencia, conta corrente) e
 * remessa de titulos para protesto em cartorio.
 *
 * Depende de dois servicos, consultados por REST (Feign) antes de gravar:
 *  - pessoa-service: RN04, so cliente recebe conta a receber; RN15, so
 *    cliente emite cheque pre-datado;
 *  - plano-conta-service: RN01, so categoria analitica recebe rateio.
 */
@SpringBootApplication
@EnableFeignClients
public class ContaReceberServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ContaReceberServiceApplication.class, args);
    }
}
