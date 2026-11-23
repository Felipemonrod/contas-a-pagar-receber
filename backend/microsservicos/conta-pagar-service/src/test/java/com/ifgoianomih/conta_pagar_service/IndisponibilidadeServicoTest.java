package com.ifgoianomih.conta_pagar_service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Transactional;

import com.ifgoianomih.conta_pagar_service.contapagar.ContaPagarRepository;
import com.ifgoianomih.conta_pagar_service.despesa.DespesaRepository;
import com.ifgoianomih.conta_pagar_service.shared.exception.ServicoIndisponivelException;

/**
 * Enunciado, secao 9: "indisponibilidade de um servico".
 *
 * Cenario: o pessoa-service ou o plano-conta-service esta fora do ar. A
 * integracao, depois de esgotar o Retry (ou com o circuito aberto), lanca
 * ServicoIndisponivelException - aqui isso e simulado direto no mock da
 * integracao. O comportamento real do Retry/Circuit Breaker esta em
 * integracao/ResilienciaPessoaIntegracaoTest.
 *
 * Resultado esperado: HTTP 503 com erro SERVICO_INDISPONIVEL (o pedido pode
 * estar correto, so nao deu para conferir agora) e NENHUM registro gravado
 * pela metade.
 */
@Transactional
@DisplayName("Indisponibilidade de um servico")
class IndisponibilidadeServicoTest extends ContaPagarTesteBase {

    @Autowired private ContaPagarRepository contaRepository;
    @Autowired private DespesaRepository despesaRepository;

    private static final String TITULO = """
            { "numeroTitulo": "%s", "pessoaId": 1, "tipoTitulo": "DUPLICATA",
              "valor": 500.00, "emissao": "2027-03-01", "vencimento": "2027-04-01",
              "rateios": [{ "planoContaId": 10, "valor": 500.00 }] }
            """;

    @Test
    @DisplayName("pessoa-service fora do ar: POST de titulo responde 503 e nenhum titulo e gravado")
    void pessoaServiceForaDoAr() throws Exception {
        doThrow(new ServicoIndisponivelException(
                "Nao foi possivel consultar o servico de pessoas. Tente novamente em alguns segundos."))
                .when(pessoaIntegracao).buscar(anyLong());

        mvc.perform(post("/api/contas-pagar")
                        .contentType(MediaType.APPLICATION_JSON).content(TITULO.formatted("IND-001")))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status", is(503)))
                .andExpect(jsonPath("$.erro", is("SERVICO_INDISPONIVEL")))
                .andExpect(jsonPath("$.mensagem",
                        is("Nao foi possivel consultar o servico de pessoas. Tente novamente em alguns segundos.")));

        assertThat(contaRepository.existsByNumeroTitulo("IND-001")).isFalse();
    }

    @Test
    @DisplayName("plano-conta-service fora do ar: POST de titulo responde 503 e nenhum titulo e gravado")
    void planoContaServiceForaDoAr() throws Exception {
        doThrow(new ServicoIndisponivelException("servico de plano de contas fora do ar"))
                .when(planoContaIntegracao).buscar(anyLong());

        mvc.perform(post("/api/contas-pagar")
                        .contentType(MediaType.APPLICATION_JSON).content(TITULO.formatted("IND-002")))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.erro", is("SERVICO_INDISPONIVEL")));

        assertThat(contaRepository.existsByNumeroTitulo("IND-002")).isFalse();
    }

    @Test
    @DisplayName("plano-conta-service fora do ar: cadastro de despesa responde 503 e nada e gravado")
    void despesaComPlanoContaForaDoAr() throws Exception {
        long antes = despesaRepository.count();
        doThrow(new ServicoIndisponivelException("servico de plano de contas fora do ar"))
                .when(planoContaIntegracao).buscar(anyLong());

        mvc.perform(post("/api/despesas")
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                { "planoContaId": 10, "descricao": "IND Conta de luz",
                                  "valorPrevisto": 250.00, "previsaoPagamento": "2027-03-10" }
                                """))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.erro", is("SERVICO_INDISPONIVEL")));

        assertThat(despesaRepository.count()).isEqualTo(antes);
    }
}
