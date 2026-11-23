package com.ifgoianomih.relatorio_service;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.ifgoianomih.relatorio_service.integracao.ContaPagarIntegracao;
import com.ifgoianomih.relatorio_service.integracao.ContaReceberIntegracao;
import com.ifgoianomih.relatorio_service.response.TituloResponse;
import com.ifgoianomih.relatorio_service.response.TituloResponse.RateioResponse;
import com.ifgoianomih.relatorio_service.shared.exception.ServicoIndisponivelException;

/**
 * Testa os tres relatorios com os servicos de origem simulados: as duas
 * classes de integracao sao trocadas por mocks, entao nenhum outro servico
 * precisa estar no ar.
 */
@SpringBootTest(properties = "eureka.client.enabled=false")
class RelatorioControllerTest {

    private static final LocalDate HOJE = LocalDate.now();
    private static final String PERIODO = "?de=2000-01-01&ate=2100-12-31";

    @Autowired
    private WebApplicationContext context;

    @MockitoBean
    private ContaPagarIntegracao contaPagar;

    @MockitoBean
    private ContaReceberIntegracao contaReceber;

    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    private static TituloResponse titulo(String numero, String situacao, String valor, String quitado,
                                         String saldo, LocalDate vencimento, RateioResponse... rateios) {
        return new TituloResponse(1L, numero, 10L, "Pessoa " + numero, situacao,
                new BigDecimal(valor), new BigDecimal(quitado), new BigDecimal(saldo),
                vencimento, List.of(rateios));
    }

    private static RateioResponse rateio(String categoria, String valor) {
        return new RateioResponse(1L, categoria, new BigDecimal(valor));
    }

    @Test
    void resumoSomaPagarEReceber() throws Exception {
        when(contaPagar.listar(any(), any())).thenReturn(List.of(
                titulo("P1", "ABERTA", "100.00", "0.00", "100.00", HOJE.minusDays(10)),
                titulo("P2", "PAGA", "50.00", "50.00", "0.00", HOJE.plusDays(5))));
        when(contaReceber.listar(any(), any())).thenReturn(List.of(
                titulo("R1", "PARCIAL", "300.00", "100.00", "200.00", HOJE.plusDays(10))));

        mvc.perform(get("/api/relatorios/resumo" + PERIODO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.de").value("2000-01-01"))
                .andExpect(jsonPath("$.ate").value("2100-12-31"))
                .andExpect(jsonPath("$.contasAPagar.quantidadeTitulos").value(2))
                .andExpect(jsonPath("$.contasAPagar.valorTotal").value(150.00))
                .andExpect(jsonPath("$.contasAPagar.valorQuitado").value(50.00))
                .andExpect(jsonPath("$.contasAPagar.saldoEmAberto").value(100.00))
                .andExpect(jsonPath("$.contasAPagar.quantidadeVencidos").value(1))
                .andExpect(jsonPath("$.contasAPagar.valorVencido").value(100.00))
                .andExpect(jsonPath("$.contasAReceber.quantidadeTitulos").value(1))
                .andExpect(jsonPath("$.contasAReceber.valorTotal").value(300.00))
                .andExpect(jsonPath("$.contasAReceber.valorQuitado").value(100.00))
                .andExpect(jsonPath("$.contasAReceber.quantidadeVencidos").value(0))
                .andExpect(jsonPath("$.saldoProjetado").value(150.00))
                .andExpect(jsonPath("$.saldoRealizado").value(50.00));
    }

    @Test
    void tituloCanceladoFicaForaDosTotais() throws Exception {
        when(contaPagar.listar(any(), any())).thenReturn(List.of(
                titulo("P1", "ABERTA", "100.00", "0.00", "100.00", HOJE.plusDays(1)),
                titulo("P2", "CANCELADA", "999.00", "0.00", "999.00", HOJE.minusDays(3))));
        when(contaReceber.listar(any(), any())).thenReturn(List.of(
                titulo("R1", "CANCELADA", "500.00", "0.00", "500.00", HOJE.plusDays(1))));

        mvc.perform(get("/api/relatorios/resumo" + PERIODO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contasAPagar.quantidadeTitulos").value(1))
                .andExpect(jsonPath("$.contasAPagar.valorTotal").value(100.00))
                .andExpect(jsonPath("$.contasAPagar.quantidadeVencidos").value(0))
                .andExpect(jsonPath("$.contasAReceber.quantidadeTitulos").value(0))
                .andExpect(jsonPath("$.contasAReceber.valorTotal").value(0))
                .andExpect(jsonPath("$.saldoProjetado").value(-100.00));
    }

    @Test
    void porCategoriaAgrupaRateiosDosDoisLados() throws Exception {
        when(contaPagar.listar(any(), any())).thenReturn(List.of(
                titulo("P1", "ABERTA", "150.00", "0.00", "150.00", HOJE,
                        rateio("21.03 - Energia Eletrica", "100.00"),
                        rateio("21.01 - Aluguel", "50.00")),
                titulo("P2", "PAGA", "30.00", "30.00", "0.00", HOJE,
                        rateio("21.03 - Energia Eletrica", "30.00"))));
        when(contaReceber.listar(any(), any())).thenReturn(List.of(
                titulo("R1", "ABERTA", "80.00", "0.00", "80.00", HOJE,
                        rateio("21.03 - Energia Eletrica", "20.00"),
                        rateio("11.01 - Vendas - Balcao", "60.00"))));

        mvc.perform(get("/api/relatorios/por-categoria" + PERIODO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                // ordenado pelo codigo
                .andExpect(jsonPath("$[0].codigo").value("11.01"))
                .andExpect(jsonPath("$[0].descricao").value("Vendas - Balcao"))
                .andExpect(jsonPath("$[0].totalAPagar").value(0))
                .andExpect(jsonPath("$[0].totalAReceber").value(60.00))
                .andExpect(jsonPath("$[1].codigo").value("21.01"))
                .andExpect(jsonPath("$[1].descricao").value("Aluguel"))
                .andExpect(jsonPath("$[1].totalAPagar").value(50.00))
                .andExpect(jsonPath("$[2].codigo").value("21.03"))
                .andExpect(jsonPath("$[2].descricao").value("Energia Eletrica"))
                .andExpect(jsonPath("$[2].totalAPagar").value(130.00))
                .andExpect(jsonPath("$[2].totalAReceber").value(20.00));
    }

    @Test
    void inadimplenciaListaSoVencidosEmAberto() throws Exception {
        when(contaPagar.listar(isNull(), isNull())).thenReturn(List.of(
                titulo("P-VENCIDO", "ABERTA", "100.00", "0.00", "100.00", HOJE.minusDays(10)),
                titulo("P-PAGO", "PAGA", "50.00", "50.00", "0.00", HOJE.minusDays(20)),
                titulo("P-CANCELADO", "CANCELADA", "70.00", "0.00", "70.00", HOJE.minusDays(30)),
                titulo("P-A-VENCER", "ABERTA", "40.00", "0.00", "40.00", HOJE.plusDays(5))));
        when(contaReceber.listar(isNull(), isNull())).thenReturn(List.of(
                titulo("R-PARCIAL", "PARCIAL", "300.00", "100.00", "200.00", HOJE.minusDays(15)),
                titulo("R-RECEBIDO", "RECEBIDA", "90.00", "90.00", "0.00", HOJE.minusDays(2))));

        mvc.perform(get("/api/relatorios/inadimplencia"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.posicaoEm").value(HOJE.toString()))
                .andExpect(jsonPath("$.totalAPagarVencido").value(100.00))
                .andExpect(jsonPath("$.totalAReceberVencido").value(200.00))
                .andExpect(jsonPath("$.titulos", hasSize(2)))
                // ordenado pelo vencimento: o mais antigo primeiro
                .andExpect(jsonPath("$.titulos[0].origem").value("CONTA_A_RECEBER"))
                .andExpect(jsonPath("$.titulos[0].numeroTitulo").value("R-PARCIAL"))
                .andExpect(jsonPath("$.titulos[0].pessoa").value("Pessoa R-PARCIAL"))
                .andExpect(jsonPath("$.titulos[0].diasAtraso").value(15))
                .andExpect(jsonPath("$.titulos[1].origem").value("CONTA_A_PAGAR"))
                .andExpect(jsonPath("$.titulos[1].numeroTitulo").value("P-VENCIDO"))
                .andExpect(jsonPath("$.titulos[1].diasAtraso").value(10));
    }

    @Test
    void servicoDeOrigemIndisponivelDevolve503ComMensagem() throws Exception {
        when(contaPagar.listar(any(), any())).thenReturn(List.of());
        when(contaReceber.listar(any(), any()))
                .thenThrow(new ServicoIndisponivelException(ContaReceberIntegracao.MENSAGEM_INDISPONIVEL));

        mvc.perform(get("/api/relatorios/resumo" + PERIODO))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.erro").value("SERVICO_INDISPONIVEL"))
                .andExpect(jsonPath("$.mensagem").value(containsString("conta-receber-service")));
    }
}
