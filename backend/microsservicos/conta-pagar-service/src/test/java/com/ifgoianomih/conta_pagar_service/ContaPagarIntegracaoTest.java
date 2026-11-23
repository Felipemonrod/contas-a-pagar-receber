package com.ifgoianomih.conta_pagar_service;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.http.MediaType;

import tools.jackson.databind.JsonNode;

/**
 * Portado do monolito. Teste de integracao: sobe o contexto inteiro e
 * exercita a API de ponta a ponta contra um banco H2 real, passando por
 * controller, service, repositorio e JPA.
 *
 * Cenario: fluxo completo de contas a pagar - validar, lancar titulo,
 * simular, pagar parcial, quitar e consultar. Os metodos rodam em ordem
 * porque cada passo depende do anterior.
 *
 * O que mudou em relacao ao monolito:
 *  - o fornecedor (id 1) e o cliente (id 2) nao sao cadastrados aqui: vem
 *    do mock do pessoa-service (ContaPagarTesteBase). Os testes de cadastro
 *    de pessoa, documento duplicado e RN13 foram para o pessoa-service
 *    (PessoaCadastroTest);
 *  - "plano de contas em arvore" e "relatorio de resumo" nao existem neste
 *    servico (moram no plano-conta-service e no relatorio) e nao foram
 *    portados.
 * Os demais cenarios e asserts sao os mesmos.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("Integracao - fluxo completo de contas a pagar")
class ContaPagarIntegracaoTest extends ContaPagarTesteBase {

    private static final Long fornecedorId = GREENSOFT;
    private static final Long clienteId = CLIENTE_PURO;
    private static Long tituloId;

    /**
     * Compara um valor monetario do JSON.
     *
     * Nao da para usar matchers numericos direto: o Jackson serializa 0 como
     * Integer e 950.00 como Double, e o matcher quebra com ClassCastException
     * conforme o valor. Comparar como BigDecimal resolve nos dois casos.
     */
    private void assertValor(String corpoJson, String campo, String esperado) {
        JsonNode no = json.readTree(corpoJson);
        for (String parte : campo.split("[.]")) {
            no = no.get(parte);
        }
        org.assertj.core.api.Assertions.assertThat(no.decimalValue())
                .as("campo %s", campo)
                .isEqualByComparingTo(esperado);
    }

    // ------------------------------------------------------------ validacoes

    @Test
    @Order(5)
    @DisplayName("campos obrigatorios ausentes resultam em 400 com a lista de campos")
    void camposObrigatorios() throws Exception {
        mvc.perform(post("/api/contas-pagar")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"valor\": -5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro", is("VALIDACAO")))
                .andExpect(jsonPath("$.campos", hasSize(6)));
    }

    @Test
    @Order(6)
    @DisplayName("RN04 - titulo a pagar para quem nao e fornecedor resulta em 422")
    void rn04() throws Exception {
        String corpo = """
                { "numeroTitulo": "ERR-001", "pessoaId": %d, "tipoTitulo": "DUPLICATA",
                  "valor": 100.00, "emissao": "2026-09-01", "vencimento": "2026-10-01" }
                """.formatted(clienteId);

        mvc.perform(post("/api/contas-pagar")
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensagem", containsString("fornecedor")));
    }

    @Test
    @Order(7)
    @DisplayName("RN01 - rateio em categoria consolidada resulta em 422")
    void rn01() throws Exception {
        String corpo = """
                { "numeroTitulo": "ERR-002", "pessoaId": %d, "tipoTitulo": "DUPLICATA",
                  "valor": 100.00, "emissao": "2026-09-01", "vencimento": "2026-10-01",
                  "rateios": [{ "planoContaId": 4, "valor": 100.00 }] }
                """.formatted(fornecedorId);

        mvc.perform(post("/api/contas-pagar")
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensagem", containsString("consolidada")));
    }

    @Test
    @Order(8)
    @DisplayName("RN12 - rateio que nao fecha com o valor resulta em 422")
    void rn12() throws Exception {
        String corpo = """
                { "numeroTitulo": "ERR-003", "pessoaId": %d, "tipoTitulo": "DUPLICATA",
                  "valor": 100.00, "emissao": "2026-09-01", "vencimento": "2026-10-01",
                  "rateios": [{ "planoContaId": 10, "valor": 70.00 }] }
                """.formatted(fornecedorId);

        mvc.perform(post("/api/contas-pagar")
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensagem", containsString("difere do valor")));
    }

    // ------------------------------------------------- lancamento e quitacao

    @Test
    @Order(10)
    @DisplayName("lanca titulo de R$ 1.000,00 rateado em duas categorias")
    void lancarTitulo() throws Exception {
        String corpo = """
                { "numeroTitulo": "DUP-123456", "pessoaId": %d, "tipoTitulo": "DUPLICATA",
                  "valor": 1000.00, "emissao": "2026-09-01", "vencimento": "2026-10-10",
                  "desconto": 50.00, "validadeDesconto": "2026-10-05", "acrescimoDia": 2.00,
                  "rateios": [{ "planoContaId": 10, "valor": 600.00 },
                              { "planoContaId": 13, "valor": 400.00 }] }
                """.formatted(fornecedorId);

        String resposta = mvc.perform(post("/api/contas-pagar")
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.situacao", is("ABERTA")))
                .andExpect(jsonPath("$.rateios", hasSize(2)))
                // Novo no microsservico: nome e rotulo copiados dos outros servicos
                .andExpect(jsonPath("$.pessoaNome", is("Greensoft Informatica Ltda")))
                .andExpect(jsonPath("$.rateios[0].categoria", is("21.03 - Energia Eletrica")))
                .andReturn().getResponse().getContentAsString();

        assertValor(resposta, "saldoDevedor", "1000.00");
        tituloId = idDaResposta(resposta);
    }

    @Test
    @Order(11)
    @DisplayName("RN05 - simulacao reflete desconto, nada ou juros conforme a data")
    void rn05SimulacaoNasTresFaixas() throws Exception {
        // dentro da validade do desconto
        String dentro = mvc.perform(get("/api/contas-pagar/{id}/simulacao", tituloId)
                        .param("data", "2026-10-03"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertValor(dentro, "descontoAplicado", "50.00");
        assertValor(dentro, "valorDevido", "950.00");

        // depois da validade, antes do vencimento
        String meio = mvc.perform(get("/api/contas-pagar/{id}/simulacao", tituloId)
                        .param("data", "2026-10-08"))
                .andReturn().getResponse().getContentAsString();
        assertValor(meio, "descontoAplicado", "0");
        assertValor(meio, "acrescimoAplicado", "0");
        assertValor(meio, "valorDevido", "1000.00");

        // 15 dias de atraso x 2,00
        String atrasado = mvc.perform(get("/api/contas-pagar/{id}/simulacao", tituloId)
                        .param("data", "2026-10-25"))
                .andReturn().getResponse().getContentAsString();
        assertValor(atrasado, "acrescimoAplicado", "30.00");
        assertValor(atrasado, "valorDevido", "1030.00");
    }

    @Test
    @Order(12)
    @DisplayName("RN09 - pagamento parcial deixa o titulo em PARCIAL")
    void rn09PagamentoParcial() throws Exception {
        String corpo = """
                { "dataPagamento": "2026-10-03", "formaPagamento": "PIX", "valorPago": 400.00 }
                """;

        String parcial = mvc.perform(post("/api/contas-pagar/{id}/pagamento", tituloId)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao", is("PARCIAL")))
                .andReturn().getResponse().getContentAsString();

        assertValor(parcial, "totalPago", "400.00");
        assertValor(parcial, "saldoDevedor", "550.00");
    }

    @Test
    @Order(13)
    @DisplayName("RN11 - alterar titulo com pagamento resulta em 422")
    void rn11() throws Exception {
        String corpo = """
                { "numeroTitulo": "DUP-123456", "pessoaId": %d, "tipoTitulo": "DUPLICATA",
                  "valor": 2000.00, "emissao": "2026-09-01", "vencimento": "2026-10-10" }
                """.formatted(fornecedorId);

        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .put("/api/contas-pagar/{id}", tituloId)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensagem", containsString("nao pode ser alterado")));
    }

    @Test
    @Order(14)
    @DisplayName("RN10 - quitar o restante sem repetir o desconto")
    void rn10QuitacaoFinal() throws Exception {
        String corpo = """
                { "dataPagamento": "2026-10-03", "formaPagamento": "BOLETO" }
                """;

        String resposta = mvc.perform(post("/api/contas-pagar/{id}/pagamento", tituloId)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao", is("PAGA")))
                .andExpect(jsonPath("$.pagamentos", hasSize(2)))
                .andReturn().getResponse().getContentAsString();

        assertValor(resposta, "saldoDevedor", "0");
        assertValor(resposta, "totalPago", "950.00");

        JsonNode pagamentos = json.readTree(resposta).get("pagamentos");
        BigDecimal somaDescontos = BigDecimal.ZERO;
        for (JsonNode p : pagamentos) {
            somaDescontos = somaDescontos.add(p.get("descontoAplicado").decimalValue());
        }
        org.assertj.core.api.Assertions.assertThat(somaDescontos)
                .as("o desconto de 50,00 e concedido uma unica vez")
                .isEqualByComparingTo("50.00");
    }

    @Test
    @Order(15)
    @DisplayName("RN07 - quitar titulo ja quitado resulta em 422")
    void rn07() throws Exception {
        String corpo = """
                { "dataPagamento": "2026-10-03", "formaPagamento": "PIX" }
                """;

        mvc.perform(post("/api/contas-pagar/{id}/pagamento", tituloId)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensagem", containsString("ja esta quitado")));
    }

    @Test
    @Order(16)
    @DisplayName("RN07 - o titulo quitado permanece consultavel com o historico")
    void historicoPreservado() throws Exception {
        mvc.perform(get("/api/contas-pagar/{id}", tituloId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numeroTitulo", is("DUP-123456")))
                .andExpect(jsonPath("$.pagamentos", hasSize(2)));
    }

    // ------------------------------------------------------------- consultas

    @Test
    @Order(17)
    @DisplayName("consulta por periodo e situacao devolve apenas o que casa")
    void consultaComFiltros() throws Exception {
        mvc.perform(get("/api/contas-pagar")
                        .param("situacao", "PAGA")
                        .param("de", "2026-09-01").param("ate", "2026-12-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].situacao", is("PAGA")));
    }

    @Test
    @Order(19)
    @DisplayName("recurso inexistente resulta em 404")
    void recursoInexistente() throws Exception {
        mvc.perform(get("/api/contas-pagar/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.erro", is("NAO_ENCONTRADO")));
    }
}
