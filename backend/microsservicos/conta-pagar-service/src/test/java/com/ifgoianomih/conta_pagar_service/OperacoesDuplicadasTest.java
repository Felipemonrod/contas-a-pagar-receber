package com.ifgoianomih.conta_pagar_service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Transactional;

import com.ifgoianomih.conta_pagar_service.contapagar.ContaPagarRepository;

/**
 * Enunciado, secao 9: "operacoes repetidas ou duplicadas".
 *
 * Cenario: o cliente reenvia a mesma requisicao (clique duplo, timeout no
 * gateway seguido de nova tentativa). Nenhuma das operacoes de escrita e
 * repetida automaticamente pelo Retry (so os GETs aos outros servicos
 * sao), entao a protecao contra duplicidade esta na regra de negocio.
 *
 * Resultados esperados:
 *  - mesmo lancamento duas vezes: 201 e depois 422, um unico titulo;
 *  - quitar titulo ja quitado: 422 (RN07), sem novo pagamento;
 *  - gerar titulo duas vezes da mesma despesa: a segunda e recusada (RN03).
 */
@Transactional
@DisplayName("Operacoes repetidas ou duplicadas")
class OperacoesDuplicadasTest extends ContaPagarTesteBase {

    @Autowired private ContaPagarRepository contaRepository;

    private static final String LANCAMENTO = """
            { "numeroTitulo": "DUPL-001", "pessoaId": 1, "tipoTitulo": "DUPLICATA",
              "valor": 800.00, "emissao": "2027-05-01", "vencimento": "2027-06-01",
              "rateios": [{ "planoContaId": 10, "valor": 800.00 }] }
            """;

    @Test
    @DisplayName("mesmo POST de lancamento enviado duas vezes: 201, depois 422, e so 1 titulo no banco")
    void lancamentoRepetido() throws Exception {
        mvc.perform(post("/api/contas-pagar")
                        .contentType(MediaType.APPLICATION_JSON).content(LANCAMENTO))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/contas-pagar")
                        .contentType(MediaType.APPLICATION_JSON).content(LANCAMENTO))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.erro", is("REGRA_NEGOCIO")))
                .andExpect(jsonPath("$.mensagem", containsString("Ja existe um titulo com o numero DUPL-001")));

        long comEsteNumero = contaRepository.findAll().stream()
                .filter(c -> "DUPL-001".equals(c.getNumeroTitulo()))
                .count();
        assertThat(comEsteNumero).isEqualTo(1);
    }

    @Test
    @DisplayName("RN07 - quitar duas vezes: a segunda quitacao e recusada com 422 e o pagamento nao duplica")
    void quitacaoRepetida() throws Exception {
        String resposta = mvc.perform(post("/api/contas-pagar")
                        .contentType(MediaType.APPLICATION_JSON).content(LANCAMENTO.replace("DUPL-001", "DUPL-002")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long id = idDaResposta(resposta);

        String quitacao = """
                { "dataPagamento": "2027-05-20", "formaPagamento": "PIX" }
                """;

        mvc.perform(post("/api/contas-pagar/{id}/pagamento", id)
                        .contentType(MediaType.APPLICATION_JSON).content(quitacao))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao", is("PAGA")));

        mvc.perform(post("/api/contas-pagar/{id}/pagamento", id)
                        .contentType(MediaType.APPLICATION_JSON).content(quitacao))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensagem", containsString("ja esta quitado")));

        mvc.perform(get("/api/contas-pagar/{id}", id))
                .andExpect(jsonPath("$.situacao", is("PAGA")))
                .andExpect(jsonPath("$.pagamentos", hasSize(1)));
    }

    @Test
    @DisplayName("RN03 - gerar titulo duas vezes da mesma despesa: a segunda e recusada com 422")
    void gerarTituloDuasVezesDaMesmaDespesa() throws Exception {
        String despesa = mvc.perform(post("/api/despesas")
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                { "planoContaId": 10, "descricao": "DUPL Conta de energia",
                                  "valorPrevisto": 300.00, "previsaoPagamento": "2027-05-10" }
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long despesaId = idDaResposta(despesa);

        mvc.perform(post("/api/despesas/{id}/gerar-titulo", despesaId)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                { "numeroTitulo": "DUPL-ENERGIA-1", "pessoaId": 1, "valor": 312.40,
                                  "emissao": "2027-05-01", "vencimento": "2027-05-15" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.realizada", is(true)))
                .andExpect(jsonPath("$.numeroTitulo", is("DUPL-ENERGIA-1")));

        // Numero diferente de proposito: assim o 422 so pode vir da RN03
        // (despesa ja realizada), e nao da checagem de numero repetido.
        mvc.perform(post("/api/despesas/{id}/gerar-titulo", despesaId)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                { "numeroTitulo": "DUPL-ENERGIA-2", "pessoaId": 1, "valor": 312.40,
                                  "emissao": "2027-05-01", "vencimento": "2027-05-15" }
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensagem", containsString("ja gerou o titulo DUPL-ENERGIA-1")));

        assertThat(contaRepository.existsByNumeroTitulo("DUPL-ENERGIA-1")).isTrue();
        assertThat(contaRepository.existsByNumeroTitulo("DUPL-ENERGIA-2")).isFalse();
    }
}
