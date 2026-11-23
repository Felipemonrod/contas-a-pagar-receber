package com.ifgoianomih.conta_pagar_service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Transactional;

import com.ifgoianomih.conta_pagar_service.contapagar.ContaPagar;
import com.ifgoianomih.conta_pagar_service.contapagar.ContaPagarRepository;

/**
 * Enunciado, secao 9: "comunicacao entre microsservicos".
 *
 * Cenario: o conta-pagar-service so grava um titulo depois de consultar o
 * pessoa-service (RN04: a pessoa e fornecedor?) e o plano-conta-service
 * (RN01: a categoria aceita lancamento?). As duas consultas sao simuladas
 * pelos mocks de ContaPagarTesteBase.
 *
 * Resultados esperados:
 *  - cada lancamento consulta a pessoa e cada categoria do rateio;
 *  - nome/documento da pessoa e rotulo da categoria ficam copiados no
 *    titulo, para que a listagem nao precise chamar os outros servicos;
 *  - 404 do servico remoto vira 404 deste servico.
 */
@Transactional
@DisplayName("Comunicacao entre microsservicos")
class ComunicacaoMicrosservicosTest extends ContaPagarTesteBase {

    @Autowired private ContaPagarRepository contaRepository;

    private String titulo(String numero, Long pessoaId, Long planoContaId) {
        return """
                { "numeroTitulo": "%s", "pessoaId": %d, "tipoTitulo": "DUPLICATA",
                  "valor": 300.00, "emissao": "2027-01-01", "vencimento": "2027-02-01",
                  "rateios": [{ "planoContaId": %d, "valor": 300.00 }] }
                """.formatted(numero, pessoaId, planoContaId);
    }

    @Test
    @DisplayName("lancar titulo consulta o pessoa-service e o plano-conta-service uma vez cada")
    void lancamentoConsultaOsDoisServicos() throws Exception {
        mvc.perform(post("/api/contas-pagar")
                        .contentType(MediaType.APPLICATION_JSON).content(titulo("COM-001", GREENSOFT, 10L)))
                .andExpect(status().isCreated());

        verify(pessoaIntegracao).buscar(GREENSOFT);
        verify(planoContaIntegracao).buscar(10L);
    }

    @Test
    @DisplayName("nome, documento e categoria vindos dos outros servicos ficam copiados no titulo")
    void dadosRemotosFicamCopiadosNoTitulo() throws Exception {
        mvc.perform(post("/api/contas-pagar")
                        .contentType(MediaType.APPLICATION_JSON).content(titulo("COM-002", GREENSOFT, 11L)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pessoaId", is(GREENSOFT.intValue())))
                .andExpect(jsonPath("$.pessoaNome", is("Greensoft Informatica Ltda")))
                .andExpect(jsonPath("$.rateios[0].planoContaId", is(11)))
                .andExpect(jsonPath("$.rateios[0].categoria", is("21.04 - Agua")));

        ContaPagar gravado = contaRepository.findByNumeroTitulo("COM-002").orElseThrow();
        assertThat(gravado.getPessoaDocumento()).isEqualTo("33.537.659/0007-11");
    }

    @Test
    @DisplayName("consultar titulos nao chama o pessoa-service nem o plano-conta-service")
    void consultaNaoChamaOutrosServicos() throws Exception {
        mvc.perform(post("/api/contas-pagar")
                        .contentType(MediaType.APPLICATION_JSON).content(titulo("COM-003", GREENSOFT, 10L)))
                .andExpect(status().isCreated());
        Mockito.clearInvocations(pessoaIntegracao, planoContaIntegracao);

        mvc.perform(get("/api/contas-pagar").param("de", "2027-01-01").param("ate", "2027-12-31"))
                .andExpect(status().isOk());

        verify(pessoaIntegracao, never()).buscar(anyLong());
        verify(planoContaIntegracao, never()).buscar(anyLong());
    }

    @Test
    @DisplayName("pessoa inexistente no pessoa-service resulta em 404 e nada e gravado")
    void pessoaInexistenteNoOutroServico() throws Exception {
        mvc.perform(post("/api/contas-pagar")
                        .contentType(MediaType.APPLICATION_JSON).content(titulo("COM-004", 999L, 10L)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.erro", is("NAO_ENCONTRADO")))
                .andExpect(jsonPath("$.mensagem", containsString("Pessoa")));

        assertThat(contaRepository.existsByNumeroTitulo("COM-004")).isFalse();
    }

    @Test
    @DisplayName("categoria inexistente no plano-conta-service resulta em 404 e nada e gravado")
    void categoriaInexistenteNoOutroServico() throws Exception {
        mvc.perform(post("/api/contas-pagar")
                        .contentType(MediaType.APPLICATION_JSON).content(titulo("COM-005", GREENSOFT, 777L)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.erro", is("NAO_ENCONTRADO")))
                .andExpect(jsonPath("$.mensagem", containsString("Categoria")));

        assertThat(contaRepository.existsByNumeroTitulo("COM-005")).isFalse();
    }
}
