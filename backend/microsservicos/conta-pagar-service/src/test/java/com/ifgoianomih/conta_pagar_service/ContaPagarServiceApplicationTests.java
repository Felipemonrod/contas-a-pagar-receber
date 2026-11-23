package com.ifgoianomih.conta_pagar_service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Cenario: o contexto Spring do conta-pagar-service sobe com H2, sem Eureka
 * e com as integracoes simuladas (ver ContaPagarTesteBase).
 * Resultado esperado: nenhuma excecao na inicializacao.
 */
@DisplayName("conta-pagar-service - contexto")
class ContaPagarServiceApplicationTests extends ContaPagarTesteBase {

    @Test
    @DisplayName("o contexto da aplicacao sobe sem erros")
    void contextoSobe() {
    }
}
