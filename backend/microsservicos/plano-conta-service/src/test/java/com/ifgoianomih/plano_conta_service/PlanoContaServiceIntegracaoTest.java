package com.ifgoianomih.plano_conta_service;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Teste de integracao do plano-conta-service: sobe o contexto inteiro e
 * exercita a API contra um H2 em memoria, passando por controller,
 * service, repositorio e JPA.
 *
 * Os testes nao dependem de ordem: os que gravam usam codigos novos e os
 * que testam regras falham antes de alterar o banco.
 *
 * Carga (data.sql): 1 ATIVO, 2 PASSIVO, 3 = "11", 4 = "21" (consolidadas);
 * 5 = "11.01" Caixa, 8 = "21.01" Fornecedores (analiticas).
 */
@SpringBootTest
@DisplayName("Integracao - plano de contas e lancamentos")
class PlanoContaServiceIntegracaoTest {

    @Autowired private WebApplicationContext contexto;

    private MockMvc mvc;

    private MockMvc mvc() {
        if (mvc == null) {
            mvc = MockMvcBuilders.webAppContextSetup(contexto).build();
        }
        return mvc;
    }

    // ------------------------------------------------------------ plano de contas

    @Test
    @DisplayName("Lista a arvore a partir das contas de primeiro nivel")
    void listaArvore() throws Exception {
        mvc().perform(get("/api/plano-contas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].codigo", is("1")))
                .andExpect(jsonPath("$[0].consolidada", is(true)))
                .andExpect(jsonPath("$[0].subcontas[0].codigo", is("11")))
                .andExpect(jsonPath("$[0].subcontas[0].codigoSuperior", is("1")))
                .andExpect(jsonPath("$[0].subcontas[0].subcontas[0].codigo", is("11.01")));
    }

    @Test
    @DisplayName("Busca uma conta pelo id")
    void buscaPorId() throws Exception {
        mvc().perform(get("/api/plano-contas/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo", is("11.01")))
                .andExpect(jsonPath("$.descricao", is("Caixa")))
                .andExpect(jsonPath("$.consolidada", is(false)))
                .andExpect(jsonPath("$.codigoSuperior", is("11")));
    }

    @Test
    @DisplayName("Conta inexistente devolve 404")
    void buscaInexistente() throws Exception {
        mvc().perform(get("/api/plano-contas/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));
    }

    @Test
    @DisplayName("Cria conta analitica sob uma consolidada")
    void criaAnalitica() throws Exception {
        mvc().perform(post("/api/plano-contas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"codigo":"21.07","descricao":"Internet","codigoSuperior":"21"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.codigo", is("21.07")))
                .andExpect(jsonPath("$.consolidada", is(false)))
                .andExpect(jsonPath("$.codigoSuperior", is("21")));
    }

    @Test
    @DisplayName("RN02 - conta analitica nao pode ter subcontas")
    void subcontaSobAnalitica() throws Exception {
        mvc().perform(post("/api/plano-contas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"codigo":"11.01.01","descricao":"Caixa interno","codigoSuperior":"11.01"}
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensagem", containsString("nao e consolidada")));
    }

    @Test
    @DisplayName("Conta com subcontas nao pode ser excluida")
    void excluiContaComSubcontas() throws Exception {
        mvc().perform(delete("/api/plano-contas/4"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensagem", containsString("subconta")));
    }

    // ------------------------------------------------------------ lancamentos

    @Test
    @DisplayName("Lanca partida dobrada entre duas contas analiticas")
    void lancamentoValido() throws Exception {
        mvc().perform(post("/api/lancamentos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"contaCreditoId":5,"contaDebitoId":8,"valor":150.00,
                                 "descricao":"Pagamento a fornecedor","data":"2026-11-23"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.contaCredito", is("11.01 - Caixa")))
                .andExpect(jsonPath("$.contaDebito", is("21.01 - Fornecedores")))
                .andExpect(jsonPath("$.status", is("ATIVO")));
    }

    @Test
    @DisplayName("RN01 - conta consolidada nao recebe lancamento")
    void lancamentoEmConsolidada() throws Exception {
        mvc().perform(post("/api/lancamentos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"contaCreditoId":5,"contaDebitoId":1,"valor":10.00,
                                 "descricao":"Teste","data":"2026-11-23"}
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensagem", containsString("consolidada")));
    }

    @Test
    @DisplayName("RN14 - debito e credito precisam ser contas diferentes")
    void lancamentoMesmaConta() throws Exception {
        mvc().perform(post("/api/lancamentos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"contaCreditoId":5,"contaDebitoId":5,"valor":10.00,
                                 "descricao":"Teste","data":"2026-11-23"}
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensagem", containsString("diferentes")));
    }

    @Test
    @DisplayName("Corpo vazio devolve 400 com os campos invalidos")
    void validacaoCorpoVazio() throws Exception {
        mvc().perform(post("/api/lancamentos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.campos", hasSize(5)));
    }
}
