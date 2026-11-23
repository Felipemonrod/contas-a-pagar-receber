package com.ifgoianomih.pessoa_service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Cenario: o contexto Spring do pessoa-service sobe com H2 e sem Eureka.
 * Resultado esperado: nenhuma excecao na inicializacao.
 */
@SpringBootTest
@DisplayName("pessoa-service - contexto")
class PessoaServiceApplicationTests {

    @Test
    @DisplayName("o contexto da aplicacao sobe sem erros")
    void contextoSobe() {
    }
}
