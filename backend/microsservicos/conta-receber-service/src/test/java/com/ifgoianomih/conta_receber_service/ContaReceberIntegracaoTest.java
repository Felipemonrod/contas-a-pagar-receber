package com.ifgoianomih.conta_receber_service;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.ifgoianomih.conta_receber_service.integracao.PessoaIntegracao;
import com.ifgoianomih.conta_receber_service.integracao.PlanoContaIntegracao;
import com.ifgoianomih.conta_receber_service.response.PessoaResponse;
import com.ifgoianomih.conta_receber_service.response.PlanoContaResponse;
import com.ifgoianomih.conta_receber_service.shared.exception.RecursoNaoEncontradoException;
import com.ifgoianomih.conta_receber_service.shared.exception.ServicoIndisponivelException;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Teste de integracao do conta-receber-service: sobe o contexto inteiro e
 * exercita a API contra um H2, passando por controller, service,
 * repositorio e JPA.
 *
 * O pessoa-service e o plano-conta-service NAO sobem nos testes. As
 * classes de integracao (que fazem a chamada Feign) sao trocadas por
 * mocks com @MockitoBean, e cada teste diz o que o "outro servico"
 * responderia: uma pessoa cliente, uma inexistente (404), o servico fora
 * do ar (503), etc.
 *
 * Cada teste lanca os proprios titulos, com numero proprio, para nao
 * depender da ordem de execucao.
 */
@SpringBootTest
@DisplayName("Integracao - conta-receber-service")
class ContaReceberIntegracaoTest {

    private static final long CLIENTE_ID = 10L;
    private static final long FORNECEDOR_ID = 20L;
    private static final long INEXISTENTE_ID = 999L;
    private static final long CLIENTE_INATIVO_ID = 30L;

    private static final long CATEGORIA_ANALITICA_ID = 7L;
    private static final long CATEGORIA_CONSOLIDADA_ID = 3L;

    @Autowired private WebApplicationContext contexto;
    @Autowired private ObjectMapper json;

    @MockitoBean private PessoaIntegracao pessoaIntegracao;
    @MockitoBean private PlanoContaIntegracao planoContaIntegracao;

    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).build();

        when(pessoaIntegracao.buscar(CLIENTE_ID)).thenReturn(new PessoaResponse(
                CLIENTE_ID, "Comercial Silva Ltda", "12.345.678/0001-90", true, List.of("CLIENTE")));
        when(pessoaIntegracao.buscar(FORNECEDOR_ID)).thenReturn(new PessoaResponse(
                FORNECEDOR_ID, "Distribuidora Souza", "98.765.432/0001-10", true, List.of("FORNECEDOR")));
        when(pessoaIntegracao.buscar(CLIENTE_INATIVO_ID)).thenReturn(new PessoaResponse(
                CLIENTE_INATIVO_ID, "Cliente Inativo ME", "11.111.111/0001-11", false, List.of("CLIENTE")));
        when(pessoaIntegracao.buscar(INEXISTENTE_ID))
                .thenThrow(new RecursoNaoEncontradoException("Pessoa", INEXISTENTE_ID));

        when(planoContaIntegracao.buscar(CATEGORIA_ANALITICA_ID)).thenReturn(new PlanoContaResponse(
                CATEGORIA_ANALITICA_ID, "11.03", "Clientes a Receber", false));
        when(planoContaIntegracao.buscar(CATEGORIA_CONSOLIDADA_ID)).thenReturn(new PlanoContaResponse(
                CATEGORIA_CONSOLIDADA_ID, "11", "ATIVO CIRCULANTE", true));
    }

    // ------------------------------------------------------------ apoio

    private ResultActions postar(String url, String corpo) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    private String tituloJson(String numero, long pessoaId, LocalDate emissao, LocalDate vencimento,
                              String valor, String rateios) {
        return """
                {"numeroTitulo":"%s","pessoaId":%d,"tipoTitulo":"DUPLICATA","valor":%s,
                 "emissao":"%s","vencimento":"%s","rateios":%s}
                """.formatted(numero, pessoaId, valor, emissao, vencimento, rateios);
    }

    /** Titulo a vencer daqui a 30 dias, sem rateio. */
    private String tituloJson(String numero, long pessoaId) {
        return tituloJson(numero, pessoaId, LocalDate.now(), LocalDate.now().plusDays(30), "1000.00", "[]");
    }

    private Long lancar(String corpo) throws Exception {
        String resposta = postar("/api/contas-receber", corpo)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(resposta).get("id").asLong();
    }

    private String recebimentoJson(String valor) throws Exception {
        String valorJson = valor == null ? "" : ",\"valorRecebido\":" + valor;
        return """
                {"dataRecebimento":"%s","formaPagamento":"PIX"%s}
                """.formatted(LocalDate.now(), valorJson);
    }

    /** Compara valor monetario do JSON como BigDecimal (0 vem Integer, 950.00 vem Double). */
    private void assertValor(String corpoJson, String campo, String esperado) {
        JsonNode no = json.readTree(corpoJson).get(campo);
        org.assertj.core.api.Assertions.assertThat(no.decimalValue())
                .as("campo %s", campo)
                .isEqualByComparingTo(esperado);
    }

    // ------------------------------------------------- titulo a receber

    @Test
    @DisplayName("Lanca titulo para cliente: 201 e copia o nome da pessoa")
    void lancaTituloParaCliente() throws Exception {
        postar("/api/contas-receber", tituloJson("CR-001", CLIENTE_ID))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pessoaId", is((int) CLIENTE_ID)))
                .andExpect(jsonPath("$.pessoaNome", is("Comercial Silva Ltda")))
                .andExpect(jsonPath("$.situacao", is("ABERTA")))
                .andExpect(jsonPath("$.tipoTitulo", is("DUPLICATA")));
    }

    @Test
    @DisplayName("RN04: pessoa que nao e cliente nao recebe conta a receber (422)")
    void rn04PessoaQueNaoEClienteRecusada() throws Exception {
        postar("/api/contas-receber", tituloJson("CR-002", FORNECEDOR_ID))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensagem", containsString("nao esta cadastrada como cliente")));
    }

    @Test
    @DisplayName("Pessoa inexistente no pessoa-service: 404")
    void pessoaInexistente() throws Exception {
        postar("/api/contas-receber", tituloJson("CR-003", INEXISTENTE_ID))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("pessoa-service fora do ar: 503")
    void pessoaServiceIndisponivel() throws Exception {
        when(pessoaIntegracao.buscar(anyLong())).thenThrow(new ServicoIndisponivelException(
                "Nao foi possivel consultar o servico de pessoas. Tente novamente em alguns segundos."));

        postar("/api/contas-receber", tituloJson("CR-004", CLIENTE_ID))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.mensagem", containsString("servico de pessoas")));
    }

    @Test
    @DisplayName("Titulo com numero repetido: 422")
    void tituloDuplicado() throws Exception {
        lancar(tituloJson("CR-005", CLIENTE_ID));

        postar("/api/contas-receber", tituloJson("CR-005", CLIENTE_ID))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensagem", containsString("Ja existe um titulo")));
    }

    @Test
    @DisplayName("Corpo vazio: 400 com a lista de campos invalidos")
    void validacaoCorpoVazio() throws Exception {
        postar("/api/contas-receber", "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro", is("VALIDACAO")));
    }

    @Test
    @DisplayName("Rateio em categoria analitica: guarda id e rotulo 'codigo - descricao'")
    void rateioCategoriaAnalitica() throws Exception {
        String rateio = "[{\"planoContaId\":%d,\"valor\":1000.00}]".formatted(CATEGORIA_ANALITICA_ID);
        postar("/api/contas-receber", tituloJson("CR-006", CLIENTE_ID,
                LocalDate.now(), LocalDate.now().plusDays(30), "1000.00", rateio))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rateios[0].planoContaId", is((int) CATEGORIA_ANALITICA_ID)))
                .andExpect(jsonPath("$.rateios[0].categoria", is("11.03 - Clientes a Receber")));
    }

    @Test
    @DisplayName("RN01: rateio em categoria consolidada e recusado (422)")
    void rateioCategoriaConsolidada() throws Exception {
        String rateio = "[{\"planoContaId\":%d,\"valor\":1000.00}]".formatted(CATEGORIA_CONSOLIDADA_ID);
        postar("/api/contas-receber", tituloJson("CR-007", CLIENTE_ID,
                LocalDate.now(), LocalDate.now().plusDays(30), "1000.00", rateio))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensagem", containsString("consolidada")));
    }

    @Test
    @DisplayName("Cliente inativado (exclusao logica) nao recebe titulo novo (422)")
    void clienteInativoRecusado() throws Exception {
        postar("/api/contas-receber", tituloJson("CR-020", CLIENTE_INATIVO_ID))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensagem", containsString("inativa")));
    }

    @Test
    @DisplayName("Alterar com vencimento anterior a emissao: 422 com a mensagem da regra")
    void alterarComVencimentoAntesDaEmissao() throws Exception {
        Long id = lancar(tituloJson("CR-021", CLIENTE_ID));

        mvc.perform(put("/api/contas-receber/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content(tituloJson("CR-021", CLIENTE_ID, LocalDate.now().plusDays(10),
                                LocalDate.now(), "1000.00", "[]")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensagem", is("O vencimento nao pode ser anterior a emissao.")));
    }

    // ------------------------------------------------------ recebimento

    @Test
    @DisplayName("Recebimento parcial vira PARCIAL; o restante quita (RECEBIDA); RN07 recusa novo recebimento")
    void recebimentoParcialQuitacaoERn07() throws Exception {
        Long id = lancar(tituloJson("CR-008", CLIENTE_ID));

        String parcial = postar("/api/contas-receber/" + id + "/recebimento", recebimentoJson("400.00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao", is("PARCIAL")))
                .andReturn().getResponse().getContentAsString();
        assertValor(parcial, "totalRecebido", "400.00");
        assertValor(parcial, "saldoDevedor", "600.00");

        // Sem valor: o sistema recebe o saldo devido na data.
        String quitado = postar("/api/contas-receber/" + id + "/recebimento", recebimentoJson(null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao", is("RECEBIDA")))
                .andReturn().getResponse().getContentAsString();
        assertValor(quitado, "saldoDevedor", "0");

        // RN07: titulo quitado nao recebe de novo.
        postar("/api/contas-receber/" + id + "/recebimento", recebimentoJson("10.00"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensagem", containsString("ja esta quitado")));
    }

    // ----------------------------------------------------------- cheque

    private String chequeJson(String numero, long pessoaId) {
        return """
                {"numeroCheque":"%s","pessoaId":%d,"contaCorrenteId":1,
                 "emissao":"%s","deposito":"%s","valor":500.00}
                """.formatted(numero, pessoaId, LocalDate.now(), LocalDate.now().plusDays(15));
    }

    @Test
    @DisplayName("RN15: cheque de cliente e aceito e copia o nome do emitente")
    void chequeDeCliente() throws Exception {
        postar("/api/cheques", chequeJson("000101", CLIENTE_ID))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pessoaId", is((int) CLIENTE_ID)))
                .andExpect(jsonPath("$.emitente", is("Comercial Silva Ltda")))
                .andExpect(jsonPath("$.contaCorrente", is("001 / 1234 / 56789-0")))
                .andExpect(jsonPath("$.situacao", is("EM_CARTEIRA")));
    }

    @Test
    @DisplayName("RN15: cheque de quem nao e cliente e recusado (422)")
    void chequeDeQuemNaoECliente() throws Exception {
        postar("/api/cheques", chequeJson("000102", FORNECEDOR_ID))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensagem", containsString("nao esta cadastrada como cliente")));
    }

    @Test
    @DisplayName("Cheque de cliente inativado e recusado (422)")
    void chequeDeClienteInativo() throws Exception {
        postar("/api/cheques", chequeJson("000103", CLIENTE_INATIVO_ID))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensagem", containsString("inativa")));
    }

    // ------------------------------------------------------------ banco

    @Test
    @DisplayName("Banco com agencia nao pode ser excluido (422)")
    void bancoComAgenciaNaoExclui() throws Exception {
        mvc.perform(delete("/api/bancos/1"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensagem", containsString("possui 1 agencia")));
    }

    // --------------------------------------------------------- cartorio

    @Test
    @DisplayName("RN16: titulo vencido e enviado a protesto; titulo quitado nao vai (422)")
    void remessaParaProtesto() throws Exception {
        // Titulo ja vencido (vencimento no passado) e em aberto.
        Long vencido = lancar(tituloJson("CR-009", CLIENTE_ID,
                LocalDate.now().minusDays(60), LocalDate.now().minusDays(30), "800.00", "[]"));

        postar("/api/remessas-cartorio", "{\"cartorioId\":1,\"contaReceberId\":%d}".formatted(vencido))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.numeroTitulo", is("CR-009")))
                .andExpect(jsonPath("$.cliente", is("Comercial Silva Ltda")))
                .andExpect(jsonPath("$.situacao", is("ENVIADA")));

        // Titulo quitado: nao faz sentido protestar.
        Long quitado = lancar(tituloJson("CR-010", CLIENTE_ID,
                LocalDate.now().minusDays(60), LocalDate.now().minusDays(30), "300.00", "[]"));
        postar("/api/contas-receber/" + quitado + "/recebimento", """
                {"dataRecebimento":"%s","formaPagamento":"DINHEIRO","valorRecebido":300.00}
                """.formatted(LocalDate.now().minusDays(40)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao", is("RECEBIDA")));

        postar("/api/remessas-cartorio", "{\"cartorioId\":1,\"contaReceberId\":%d}".formatted(quitado))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensagem", containsString("ja esta quitado")));
    }
}
