package com.ifgoianomih.conta_pagar_service;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Transactional;

@Transactional
@DisplayName("Alteracao de titulo")
class AlteracaoTituloTest extends ContaPagarTesteBase {

    private Long fornecedorA;
    private Long fornecedorB;
    private Long tituloId;

    @BeforeEach
    void preparar() throws Exception {
        fornecedorA = FORNECEDOR_A;
        fornecedorB = FORNECEDOR_B;

        String corpo = """
                { "numeroTitulo": "ALT-ORIGINAL", "pessoaId": %d, "tipoTitulo": "DUPLICATA",
                  "valor": 1000.00, "emissao": "2026-09-01", "vencimento": "2026-10-10",
                  "rateios": [{ "planoContaId": 10, "valor": 600.00 },
                              { "planoContaId": 13, "valor": 400.00 }] }
                """.formatted(fornecedorA);

        String resposta = mvc.perform(post("/api/contas-pagar")
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        tituloId = idDaResposta(resposta);
    }

    @Test
    @DisplayName("reenviar exatamente o mesmo rateio nao pode estourar erro de unicidade")
    void reenviarMesmoRateio() throws Exception {
        String corpo = """
                { "numeroTitulo": "ALT-ORIGINAL", "pessoaId": %d, "tipoTitulo": "DUPLICATA",
                  "valor": 1000.00, "emissao": "2026-09-01", "vencimento": "2026-10-20",
                  "rateios": [{ "planoContaId": 10, "valor": 600.00 },
                              { "planoContaId": 13, "valor": 400.00 }] }
                """.formatted(fornecedorA);

        mvc.perform(put("/api/contas-pagar/{id}", tituloId)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rateios", hasSize(2)))
                .andExpect(jsonPath("$.vencimento", is("2026-10-20")));
    }

    @Test
    @DisplayName("trocar as categorias do rateio funciona")
    void trocarCategoriasDoRateio() throws Exception {
        String corpo = """
                { "numeroTitulo": "ALT-ORIGINAL", "pessoaId": %d, "tipoTitulo": "DUPLICATA",
                  "valor": 1000.00, "emissao": "2026-09-01", "vencimento": "2026-10-10",
                  "rateios": [{ "planoContaId": 11, "valor": 1000.00 }] }
                """.formatted(fornecedorA);

        mvc.perform(put("/api/contas-pagar/{id}", tituloId)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rateios", hasSize(1)))
                .andExpect(jsonPath("$.rateios[0].planoContaId", is(11)));
    }

    @Test
    @DisplayName("alterar o numero do titulo grava de verdade")
    void alterarNumeroTitulo() throws Exception {
        String corpo = """
                { "numeroTitulo": "ALT-CORRIGIDO", "pessoaId": %d, "tipoTitulo": "DUPLICATA",
                  "valor": 1000.00, "emissao": "2026-09-01", "vencimento": "2026-10-10" }
                """.formatted(fornecedorA);

        mvc.perform(put("/api/contas-pagar/{id}", tituloId)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numeroTitulo", is("ALT-CORRIGIDO")));

        mvc.perform(get("/api/contas-pagar/{id}", tituloId))
                .andExpect(jsonPath("$.numeroTitulo", is("ALT-CORRIGIDO")));
    }

    @Test
    @DisplayName("alterar o fornecedor grava de verdade")
    void alterarFornecedor() throws Exception {
        String corpo = """
                { "numeroTitulo": "ALT-ORIGINAL", "pessoaId": %d, "tipoTitulo": "DUPLICATA",
                  "valor": 1000.00, "emissao": "2026-09-01", "vencimento": "2026-10-10" }
                """.formatted(fornecedorB);

        mvc.perform(put("/api/contas-pagar/{id}", tituloId)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pessoaId", is(fornecedorB.intValue())))
                .andExpect(jsonPath("$.pessoaNome", is("Fornecedor B Ltda")));
    }

    @Test
    @DisplayName("alterar o tipo do titulo grava de verdade")
    void alterarTipoTitulo() throws Exception {
        String corpo = """
                { "numeroTitulo": "ALT-ORIGINAL", "pessoaId": %d, "tipoTitulo": "NOTA_PROMISSORIA",
                  "valor": 1000.00, "emissao": "2026-09-01", "vencimento": "2026-10-10" }
                """.formatted(fornecedorA);

        mvc.perform(put("/api/contas-pagar/{id}", tituloId)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipoTitulo", is("NOTA_PROMISSORIA")));
    }

    @Test
    @DisplayName("RN04 continua valendo na alteracao: nao aceita trocar para quem nao e fornecedor")
    void alterarParaPessoaSemPapel() throws Exception {
        Long cliente = CLIENTE_PURO;

        String corpo = """
                { "numeroTitulo": "ALT-ORIGINAL", "pessoaId": %d, "tipoTitulo": "DUPLICATA",
                  "valor": 1000.00, "emissao": "2026-09-01", "vencimento": "2026-10-10" }
                """.formatted(cliente);

        mvc.perform(put("/api/contas-pagar/{id}", tituloId)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("nao aceita mudar para um numero de titulo que ja existe")
    void alterarParaNumeroDuplicado() throws Exception {
        String outro = """
                { "numeroTitulo": "ALT-OUTRO", "pessoaId": %d, "tipoTitulo": "DUPLICATA",
                  "valor": 500.00, "emissao": "2026-09-01", "vencimento": "2026-10-10" }
                """.formatted(fornecedorA);
        mvc.perform(post("/api/contas-pagar")
                        .contentType(MediaType.APPLICATION_JSON).content(outro))
                .andExpect(status().isCreated());

        String corpo = """
                { "numeroTitulo": "ALT-OUTRO", "pessoaId": %d, "tipoTitulo": "DUPLICATA",
                  "valor": 1000.00, "emissao": "2026-09-01", "vencimento": "2026-10-10" }
                """.formatted(fornecedorA);

        mvc.perform(put("/api/contas-pagar/{id}", tituloId)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("alterar com vencimento anterior a emissao: 422 com a mensagem da regra")
    void alterarComVencimentoAntesDaEmissao() throws Exception {
        String corpo = """
                { "numeroTitulo": "ALT-ORIGINAL", "pessoaId": %d, "tipoTitulo": "DUPLICATA",
                  "valor": 1000.00, "emissao": "2026-10-10", "vencimento": "2026-09-01" }
                """.formatted(fornecedorA);

        mvc.perform(put("/api/contas-pagar/{id}", tituloId)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensagem", is("O vencimento nao pode ser anterior a emissao.")));
    }
}
