package com.ifgoianomih.pessoa_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Microsservico de pessoas: clientes e fornecedores.
 *
 * Nao depende de nenhum outro servico. E consultado pelo
 * conta-pagar-service (RN04: so fornecedor recebe conta a pagar) e pelo
 * conta-receber-service (RN04: so cliente recebe conta a receber).
 */
@SpringBootApplication
public class PessoaServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(PessoaServiceApplication.class, args);
    }
}
