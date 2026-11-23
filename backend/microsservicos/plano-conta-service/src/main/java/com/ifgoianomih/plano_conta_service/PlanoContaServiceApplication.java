package com.ifgoianomih.plano_conta_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Microsservico do plano de contas e dos lancamentos contabeis.
 *
 * Nao depende de nenhum outro servico. E consultado pelo
 * conta-pagar-service e pelo conta-receber-service para validar a
 * categoria do rateio (RN01: so conta analitica recebe lancamento).
 *
 * O lancamento contabil fica aqui porque suas duas contas (credito e
 * debito) sao contas do plano: as FKs continuam dentro do mesmo banco.
 */
@SpringBootApplication
public class PlanoContaServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(PlanoContaServiceApplication.class, args);
    }
}
