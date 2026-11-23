package com.ifgoianomih.conta_pagar_service.contapagar;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.ifgoianomih.conta_pagar_service.contapagar.dto.ContaPagarRequest;
import com.ifgoianomih.conta_pagar_service.contapagar.dto.QuitacaoRequest;
import com.ifgoianomih.conta_pagar_service.contapagar.dto.RateioRequest;
import com.ifgoianomih.conta_pagar_service.dominio.FormaPagamento;
import com.ifgoianomih.conta_pagar_service.dominio.FormaPagamentoRepository;
import com.ifgoianomih.conta_pagar_service.dominio.SituacaoConta;
import com.ifgoianomih.conta_pagar_service.dominio.SituacaoContaRepository;
import com.ifgoianomih.conta_pagar_service.dominio.Situacoes;
import com.ifgoianomih.conta_pagar_service.dominio.TipoTitulo;
import com.ifgoianomih.conta_pagar_service.dominio.TipoTituloRepository;
import com.ifgoianomih.conta_pagar_service.integracao.PessoaIntegracao;
import com.ifgoianomih.conta_pagar_service.integracao.PlanoContaIntegracao;
import com.ifgoianomih.conta_pagar_service.response.PessoaResponse;
import com.ifgoianomih.conta_pagar_service.response.PlanoContaResponse;
import com.ifgoianomih.conta_pagar_service.shared.encargo.CalculadoraEncargos;
import com.ifgoianomih.conta_pagar_service.shared.encargo.DescontoPorPontualidade;
import com.ifgoianomih.conta_pagar_service.shared.encargo.JurosPorAtraso;
import com.ifgoianomih.conta_pagar_service.shared.exception.NegocioException;
import com.ifgoianomih.conta_pagar_service.shared.exception.RecursoNaoEncontradoException;
import com.ifgoianomih.conta_pagar_service.shared.exception.ServicoIndisponivelException;

/**
 * Portado do monolito. Cenario: regras de negocio do lancamento e da
 * quitacao, com os repositorios simulados. Sem banco e sem contexto
 * Spring: o alvo aqui e a regra.
 *
 * No monolito pessoa e plano de contas vinham de repositorios locais; no
 * microsservico vem do pessoa-service e do plano-conta-service, entao os
 * mocks passam a ser PessoaIntegracao e PlanoContaIntegracao, devolvendo
 * PessoaResponse e PlanoContaResponse. Cenarios e asserts sao os mesmos.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("ContaPagarService - regras de negocio")
class ContaPagarServiceTest {

    @Mock private ContaPagarRepository contaRepository;
    @Mock private PessoaIntegracao pessoaIntegracao;
    @Mock private PlanoContaIntegracao planoContaIntegracao;
    @Mock private TipoTituloRepository tipoTituloRepository;
    @Mock private SituacaoContaRepository situacaoRepository;
    @Mock private FormaPagamentoRepository formaPagamentoRepository;

    private ContaPagarService service;

    private PessoaResponse fornecedor;
    private PessoaResponse cliente;
    private PlanoContaResponse categoriaAnalitica;
    private PlanoContaResponse categoriaConsolidada;

    @BeforeEach
    void preparar() {
        CalculadoraEncargos calculadora = new CalculadoraEncargos(
                List.of(new DescontoPorPontualidade(), new JurosPorAtraso()));

        service = new ContaPagarService(contaRepository, pessoaIntegracao, planoContaIntegracao,
                tipoTituloRepository, situacaoRepository, formaPagamentoRepository,
                calculadora, new ContaPagarMapper());

        fornecedor = pessoaCom(1L, "Greensoft Informatica Ltda", "FORNECEDOR");
        cliente = pessoaCom(2L, "Cliente Puro SA", "CLIENTE");

        categoriaAnalitica = planoConta(10L, "21.03", "Energia Eletrica", false);
        categoriaConsolidada = planoConta(4L, "21", "PASSIVO CIRCULANTE", true);

        when(pessoaIntegracao.buscar(1L)).thenReturn(fornecedor);
        when(pessoaIntegracao.buscar(2L)).thenReturn(cliente);
        when(planoContaIntegracao.buscar(10L)).thenReturn(categoriaAnalitica);
        when(planoContaIntegracao.buscar(4L)).thenReturn(categoriaConsolidada);
        when(tipoTituloRepository.findByCodigo("DUPLICATA"))
                .thenReturn(Optional.of(dominio(new TipoTitulo(), "DUPLICATA")));
        when(formaPagamentoRepository.findByCodigo("PIX"))
                .thenReturn(Optional.of(dominio(new FormaPagamento(), "PIX")));
        for (String s : new String[] { Situacoes.ABERTA, Situacoes.PARCIAL, Situacoes.PAGA,
                                       Situacoes.VENCIDA, Situacoes.CANCELADA }) {
            when(situacaoRepository.findByCodigo(s)).thenReturn(Optional.of(situacao(s)));
        }
        when(contaRepository.save(any(ContaPagar.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));
    }

    // ---------------------------------------------------------------- apoio

    /** O que o pessoa-service devolveria para esta pessoa. */
    private PessoaResponse pessoaCom(Long id, String nome, String... papeis) {
        return new PessoaResponse(id, nome, "doc-" + id, true, List.of(papeis));
    }

    private <T> T dominio(T entidade, String codigo) {
        if (entidade instanceof TipoTitulo t) { t.setCodigo(codigo); t.setDescricao(codigo); }
        if (entidade instanceof FormaPagamento f) { f.setCodigo(codigo); f.setDescricao(codigo); }
        return entidade;
    }

    private SituacaoConta situacao(String codigo) {
        SituacaoConta s = new SituacaoConta();
        s.setCodigo(codigo);
        s.setDescricao(codigo);
        return s;
    }

    /** O que o plano-conta-service devolveria para esta categoria. */
    private PlanoContaResponse planoConta(Long id, String codigo, String descricao, boolean consolidada) {
        return new PlanoContaResponse(id, codigo, descricao, consolidada);
    }

    private ContaPagarRequest pedido(Long pessoaId, String valor, List<RateioRequest> rateios) {
        return new ContaPagarRequest("DUP-001", pessoaId, "DUPLICATA", new BigDecimal(valor),
                LocalDate.of(2026, 9, 1), LocalDate.of(2026, 10, 10),
                new BigDecimal("50.00"), LocalDate.of(2026, 10, 5), new BigDecimal("2.00"),
                null, rateios);
    }

    // ------------------------------------------------------------ lancamento

    @Test
    @DisplayName("lanca o titulo quando tudo esta valido")
    void lancamentoValido() {
        var resposta = service.lancar(pedido(1L, "1000.00",
                List.of(new RateioRequest(10L, new BigDecimal("1000.00")))));

        assertThat(resposta.numeroTitulo()).isEqualTo("DUP-001");
        assertThat(resposta.situacao()).isEqualTo(Situacoes.ABERTA);
        assertThat(resposta.rateios()).hasSize(1);
        verify(contaRepository).save(any(ContaPagar.class));
    }

    @Test
    @DisplayName("RN04 - recusa titulo para quem nao e fornecedor")
    void rn04PessoaSemPapelDeFornecedor() {
        assertThatThrownBy(() -> service.lancar(pedido(2L, "1000.00", null)))
                .isInstanceOf(NegocioException.class)
                .hasMessageContaining("Cliente Puro SA")
                .hasMessageContaining("fornecedor");

        verify(contaRepository, never()).save(any());
    }

    @Test
    @DisplayName("RN01 - recusa rateio em categoria consolidada")
    void rn01CategoriaConsolidada() {
        assertThatThrownBy(() -> service.lancar(pedido(1L, "100.00",
                List.of(new RateioRequest(4L, new BigDecimal("100.00"))))))
                .isInstanceOf(NegocioException.class)
                .hasMessageContaining("consolidada");

        verify(contaRepository, never()).save(any());
    }

    @Test
    @DisplayName("RN12 - recusa rateio cuja soma difere do valor do titulo")
    void rn12RateioNaoFecha() {
        assertThatThrownBy(() -> service.lancar(pedido(1L, "100.00",
                List.of(new RateioRequest(10L, new BigDecimal("70.00"))))))
                .isInstanceOf(NegocioException.class)
                .hasMessageContaining("difere do valor");
    }

    @Test
    @DisplayName("aceita rateio dividido entre categorias quando a soma fecha")
    void rateioDivididoQueFecha() {
        when(planoContaIntegracao.buscar(13L))
                .thenReturn(planoConta(13L, "21.06", "Condominio", false));

        var resposta = service.lancar(pedido(1L, "1000.00", List.of(
                new RateioRequest(10L, new BigDecimal("600.00")),
                new RateioRequest(13L, new BigDecimal("400.00")))));

        assertThat(resposta.rateios()).hasSize(2);
    }

    @Test
    @DisplayName("recusa numero de titulo ja existente")
    void numeroDuplicado() {
        when(contaRepository.existsByNumeroTitulo("DUP-001")).thenReturn(true);

        assertThatThrownBy(() -> service.lancar(pedido(1L, "100.00", null)))
                .isInstanceOf(NegocioException.class)
                .hasMessageContaining("Ja existe um titulo");
    }

    @Test
    @DisplayName("recusa vencimento anterior a emissao")
    void vencimentoAntesDaEmissao() {
        ContaPagarRequest req = new ContaPagarRequest("DUP-002", 1L, "DUPLICATA",
                new BigDecimal("100.00"), LocalDate.of(2026, 10, 1), LocalDate.of(2026, 9, 1),
                null, null, null, null, null);

        assertThatThrownBy(() -> service.lancar(req))
                .isInstanceOf(NegocioException.class)
                .hasMessageContaining("vencimento");
    }

    @Test
    @DisplayName("pessoa inexistente resulta em 404, nao em erro de regra")
    void pessoaInexistente() {
        // O pessoa-service respondeu 404; a integracao traduz para esta excecao.
        when(pessoaIntegracao.buscar(99L)).thenThrow(new RecursoNaoEncontradoException("Pessoa", 99L));

        assertThatThrownBy(() -> service.lancar(pedido(99L, "100.00", null)))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    @DisplayName("recusa titulo novo para fornecedor inativado (exclusao logica)")
    void fornecedorInativo() {
        when(pessoaIntegracao.buscar(5L)).thenReturn(
                new PessoaResponse(5L, "Fornecedor Inativo", "doc-5", false, List.of("FORNECEDOR")));

        assertThatThrownBy(() -> service.lancar(pedido(5L, "100.00", null)))
                .isInstanceOf(NegocioException.class)
                .hasMessageContaining("inativa");

        verify(contaRepository, never()).save(any());
    }

    @Test
    @DisplayName("pessoa-service indisponivel: o erro sobe como 503 e nada e gravado")
    void pessoaServiceIndisponivel() {
        when(pessoaIntegracao.buscar(1L))
                .thenThrow(new ServicoIndisponivelException("servico de pessoas fora do ar"));

        assertThatThrownBy(() -> service.lancar(pedido(1L, "100.00", null)))
                .isInstanceOf(ServicoIndisponivelException.class);

        verify(contaRepository, never()).save(any());
    }

    @Test
    @DisplayName("plano-conta-service indisponivel: o erro sobe como 503 e nada e gravado")
    void planoContaServiceIndisponivel() {
        when(planoContaIntegracao.buscar(10L))
                .thenThrow(new ServicoIndisponivelException("servico de plano de contas fora do ar"));

        assertThatThrownBy(() -> service.lancar(pedido(1L, "100.00",
                List.of(new RateioRequest(10L, new BigDecimal("100.00"))))))
                .isInstanceOf(ServicoIndisponivelException.class);

        verify(contaRepository, never()).save(any());
    }

    // -------------------------------------------------------------- quitacao

    private ContaPagar tituloEmAberto() {
        ContaPagar conta = new ContaPagar();
        conta.setId(1L);
        conta.setNumeroTitulo("DUP-001");
        conta.setPessoaId(fornecedor.id());
        conta.setPessoaNome(fornecedor.nome());
        conta.setPessoaDocumento(fornecedor.documento());
        conta.setTipoTitulo(dominio(new TipoTitulo(), "DUPLICATA"));
        conta.setSituacao(situacao(Situacoes.ABERTA));
        conta.setValor(new BigDecimal("1000.00"));
        conta.setEmissao(LocalDate.of(2026, 9, 1));
        conta.setVencimento(LocalDate.of(2026, 10, 10));
        conta.setDesconto(new BigDecimal("50.00"));
        conta.setValidadeDesconto(LocalDate.of(2026, 10, 5));
        conta.setAcrescimoDia(new BigDecimal("2.00"));
        when(contaRepository.findById(1L)).thenReturn(Optional.of(conta));
        return conta;
    }

    @Test
    @DisplayName("quitacao integral dentro da validade aplica o desconto e marca PAGA")
    void quitacaoIntegralComDesconto() {
        tituloEmAberto();

        var resposta = service.quitar(1L,
                new QuitacaoRequest(LocalDate.of(2026, 10, 3), "PIX", null, null));

        assertThat(resposta.situacao()).isEqualTo(Situacoes.PAGA);
        assertThat(resposta.totalPago()).isEqualByComparingTo("950.00");
        assertThat(resposta.saldoDevedor()).isEqualByComparingTo("0");
    }

    @Test
    @DisplayName("RN09 - pagamento parcial deixa a situacao em PARCIAL")
    void quitacaoParcial() {
        tituloEmAberto();

        var resposta = service.quitar(1L, new QuitacaoRequest(
                LocalDate.of(2026, 10, 3), "PIX", new BigDecimal("400.00"), null));

        assertThat(resposta.situacao()).isEqualTo(Situacoes.PARCIAL);
        assertThat(resposta.saldoDevedor()).isEqualByComparingTo("550.00");
    }

    @Test
    @DisplayName("quitacao apos o vencimento cobra os juros do periodo")
    void quitacaoComJuros() {
        tituloEmAberto();

        var resposta = service.quitar(1L,
                new QuitacaoRequest(LocalDate.of(2026, 10, 25), "PIX", null, null));

        // 15 dias de atraso x 2,00 = 30,00 acima do valor
        assertThat(resposta.totalPago()).isEqualByComparingTo("1030.00");
        assertThat(resposta.situacao()).isEqualTo(Situacoes.PAGA);
    }

    @Test
    @DisplayName("RN07 - recusa quitar titulo ja quitado")
    void rn07TituloJaQuitado() {
        ContaPagar conta = tituloEmAberto();
        Pagamento quitacao = new Pagamento();
        quitacao.setValorPago(new BigDecimal("950.00"));
        quitacao.setDescontoAplicado(new BigDecimal("50.00"));
        quitacao.setAcrescimoAplicado(BigDecimal.ZERO);
        conta.getPagamentos().add(quitacao);

        assertThatThrownBy(() -> service.quitar(1L,
                new QuitacaoRequest(LocalDate.of(2026, 10, 3), "PIX", null, null)))
                .isInstanceOf(NegocioException.class)
                .hasMessageContaining("ja esta quitado");
    }

    @Test
    @DisplayName("recusa quitar titulo cancelado")
    void tituloCancelado() {
        tituloEmAberto().setSituacao(situacao(Situacoes.CANCELADA));

        assertThatThrownBy(() -> service.quitar(1L,
                new QuitacaoRequest(LocalDate.of(2026, 10, 3), "PIX", null, null)))
                .isInstanceOf(NegocioException.class)
                .hasMessageContaining("cancelado");
    }

    @Test
    @DisplayName("recusa pagamento maior que o valor devido na data")
    void pagamentoAcimaDoDevido() {
        tituloEmAberto();

        assertThatThrownBy(() -> service.quitar(1L, new QuitacaoRequest(
                LocalDate.of(2026, 10, 3), "PIX", new BigDecimal("5000.00"), null)))
                .isInstanceOf(NegocioException.class)
                .hasMessageContaining("excede o devido");
    }

    @Test
    @DisplayName("recusa pagamento anterior a emissao do titulo")
    void pagamentoAntesDaEmissao() {
        tituloEmAberto();

        assertThatThrownBy(() -> service.quitar(1L, new QuitacaoRequest(
                LocalDate.of(2026, 1, 1), "PIX", null, null)))
                .isInstanceOf(NegocioException.class)
                .hasMessageContaining("anterior a emissao");
    }

    @Test
    @DisplayName("forma de pagamento invalida e recusada")
    void formaPagamentoInvalida() {
        tituloEmAberto();
        when(formaPagamentoRepository.findByCodigo("BITCOIN")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.quitar(1L, new QuitacaoRequest(
                LocalDate.of(2026, 10, 3), "BITCOIN", null, null)))
                .isInstanceOf(NegocioException.class)
                .hasMessageContaining("Forma de pagamento invalida");
    }

    // ---------------------------------------------------- alteracao e cancelamento

    @Test
    @DisplayName("RN11 - recusa alterar titulo que ja tem pagamento")
    void rn11AlterarComPagamento() {
        ContaPagar conta = tituloEmAberto();
        Pagamento p = new Pagamento();
        p.setValorPago(new BigDecimal("100.00"));
        p.setDescontoAplicado(BigDecimal.ZERO);
        p.setAcrescimoAplicado(BigDecimal.ZERO);
        conta.getPagamentos().add(p);

        assertThatThrownBy(() -> service.alterar(1L, pedido(1L, "2000.00", null)))
                .isInstanceOf(NegocioException.class)
                .hasMessageContaining("nao pode ser alterado");
    }

    @Test
    @DisplayName("RN11 - recusa cancelar titulo que ja tem pagamento")
    void rn11CancelarComPagamento() {
        ContaPagar conta = tituloEmAberto();
        Pagamento p = new Pagamento();
        p.setValorPago(new BigDecimal("100.00"));
        p.setDescontoAplicado(BigDecimal.ZERO);
        p.setAcrescimoAplicado(BigDecimal.ZERO);
        conta.getPagamentos().add(p);

        assertThatThrownBy(() -> service.cancelar(1L))
                .isInstanceOf(NegocioException.class)
                .hasMessageContaining("nao pode ser cancelado");
    }

    @Test
    @DisplayName("RN07 - cancelar muda a situacao e mantem o registro")
    void cancelamentoMantemRegistro() {
        tituloEmAberto();

        var resposta = service.cancelar(1L);

        assertThat(resposta.situacao()).isEqualTo(Situacoes.CANCELADA);
        assertThat(resposta.numeroTitulo()).isEqualTo("DUP-001");
        verify(contaRepository).save(any(ContaPagar.class));
    }

    @Test
    @DisplayName("titulo inexistente resulta em 404")
    void tituloInexistente() {
        when(contaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.buscar(99L))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessageContaining("99");
    }
}
