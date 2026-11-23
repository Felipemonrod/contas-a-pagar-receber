package com.ifgoianomih.relatorio_service.relatorio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

import org.springframework.stereotype.Service;

import com.ifgoianomih.relatorio_service.integracao.ContaPagarIntegracao;
import com.ifgoianomih.relatorio_service.integracao.ContaReceberIntegracao;
import com.ifgoianomih.relatorio_service.relatorio.RelatorioDtos.InadimplenciaResponse;
import com.ifgoianomih.relatorio_service.relatorio.RelatorioDtos.PosicaoResponse;
import com.ifgoianomih.relatorio_service.relatorio.RelatorioDtos.ResumoFinanceiroResponse;
import com.ifgoianomih.relatorio_service.relatorio.RelatorioDtos.TituloVencidoResponse;
import com.ifgoianomih.relatorio_service.relatorio.RelatorioDtos.TotalPorCategoriaResponse;
import com.ifgoianomih.relatorio_service.response.TituloResponse;

/**
 * Consultas financeiras consolidadas (livro, cap. 18).
 *
 * No monolito este service lia direto os repositorios de contas a pagar e
 * a receber. Agora esses dados moram em outros microsservicos, entao ele
 * trabalha sobre os DTOs (TituloResponse) que chegam por REST, via
 * ContaPagarIntegracao e ContaReceberIntegracao. As regras de calculo sao
 * as mesmas do monolito, com uma correcao (ver o metodo validos()).
 */
@Service
public class RelatorioService {

    // Codigos de situacao (os mesmos da migration V2 dos servicos de origem).
    static final String ABERTA = "ABERTA";
    static final String PARCIAL = "PARCIAL";
    static final String VENCIDA = "VENCIDA";
    static final String CANCELADA = "CANCELADA";

    private static final Set<String> SITUACOES_EM_ABERTO = Set.of(ABERTA, PARCIAL, VENCIDA);

    static final String ORIGEM_PAGAR = "CONTA_A_PAGAR";
    static final String ORIGEM_RECEBER = "CONTA_A_RECEBER";

    private final ContaPagarIntegracao contaPagar;
    private final ContaReceberIntegracao contaReceber;

    public RelatorioService(ContaPagarIntegracao contaPagar, ContaReceberIntegracao contaReceber) {
        this.contaPagar = contaPagar;
        this.contaReceber = contaReceber;
    }

    // ------------------------------------------------------------------
    // Resumo do periodo
    // ------------------------------------------------------------------

    public ResumoFinanceiroResponse resumo(LocalDate de, LocalDate ate) {
        LocalDate inicio = de != null ? de : LocalDate.now().withDayOfMonth(1);
        LocalDate fim = ate != null ? ate : inicio.plusMonths(1).minusDays(1);

        List<TituloResponse> pagar = validos(contaPagar.listar(inicio, fim));
        List<TituloResponse> receber = validos(contaReceber.listar(inicio, fim));

        PosicaoResponse posicaoPagar = posicao(pagar);
        PosicaoResponse posicaoReceber = posicao(receber);

        // Projetado: tudo que esta previsto no periodo, quitado ou nao.
        BigDecimal saldoProjetado = posicaoReceber.valorTotal().subtract(posicaoPagar.valorTotal());
        // Realizado: somente o que ja entrou e saiu de fato.
        BigDecimal saldoRealizado = posicaoReceber.valorQuitado().subtract(posicaoPagar.valorQuitado());

        return new ResumoFinanceiroResponse(inicio, fim, posicaoPagar, posicaoReceber,
                saldoProjetado, saldoRealizado);
    }

    private PosicaoResponse posicao(List<TituloResponse> titulos) {
        List<TituloResponse> vencidos = titulos.stream().filter(this::emAbertoEVencido).toList();
        return new PosicaoResponse(
                titulos.size(),
                soma(titulos, TituloResponse::valor),
                soma(titulos, TituloResponse::totalQuitado),
                soma(titulos, TituloResponse::saldoDevedor),
                vencidos.size(),
                soma(vencidos, TituloResponse::saldoDevedor));
    }

    // ------------------------------------------------------------------
    // Totais por categoria do plano de contas
    // ------------------------------------------------------------------

    public List<TotalPorCategoriaResponse> porCategoria(LocalDate de, LocalDate ate) {
        LocalDate inicio = de != null ? de : LocalDate.now().withDayOfMonth(1);
        LocalDate fim = ate != null ? ate : inicio.plusMonths(1).minusDays(1);

        // chave: codigo da categoria -> [descricao, total a pagar, total a receber]
        Map<String, Acumulado> mapa = new LinkedHashMap<>();

        validos(contaPagar.listar(inicio, fim)).forEach(c -> rateios(c).forEach(r -> {
            Acumulado a = acumuladoDa(mapa, r.categoria());
            a.aPagar = a.aPagar.add(valorOuZero(r.valor()));
        }));

        validos(contaReceber.listar(inicio, fim)).forEach(c -> rateios(c).forEach(r -> {
            Acumulado a = acumuladoDa(mapa, r.categoria());
            a.aReceber = a.aReceber.add(valorOuZero(r.valor()));
        }));

        return mapa.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(e -> new TotalPorCategoriaResponse(
                        e.getKey(), e.getValue().descricao, e.getValue().aPagar, e.getValue().aReceber))
                .toList();
    }

    /**
     * No monolito o codigo e a descricao vinham da entidade PlanoConta. Agora
     * o titulo traz so o rotulo "codigo - descricao" (ex.: "21.03 - Energia
     * Eletrica"): o codigo e o que vem antes do primeiro " - ", a descricao o
     * que vem depois. O agrupamento continua sendo pelo codigo.
     */
    private Acumulado acumuladoDa(Map<String, Acumulado> mapa, String categoria) {
        String rotulo = categoria != null ? categoria : "";
        int separador = rotulo.indexOf(" - ");
        String codigo = separador >= 0 ? rotulo.substring(0, separador).trim() : rotulo.trim();
        String descricao = separador >= 0 ? rotulo.substring(separador + 3).trim() : "";
        return mapa.computeIfAbsent(codigo, k -> new Acumulado(descricao));
    }

    private List<TituloResponse.RateioResponse> rateios(TituloResponse titulo) {
        return titulo.rateios() != null ? titulo.rateios() : List.of();
    }

    /** Acumulador auxiliar do agrupamento por categoria. */
    private static final class Acumulado {
        private final String descricao;
        private BigDecimal aPagar = BigDecimal.ZERO;
        private BigDecimal aReceber = BigDecimal.ZERO;

        private Acumulado(String descricao) {
            this.descricao = descricao;
        }
    }

    // ------------------------------------------------------------------
    // Inadimplencia
    // ------------------------------------------------------------------

    /**
     * Sem filtro de periodo de proposito (igual ao monolito): inadimplencia
     * e tudo que esta vencido e em aberto hoje, nao importa o mes.
     */
    public InadimplenciaResponse inadimplencia() {
        LocalDate hoje = LocalDate.now();
        List<TituloVencidoResponse> titulos = new ArrayList<>();

        adicionarVencidos(titulos, ORIGEM_PAGAR, contaPagar.listar(null, null), hoje);
        adicionarVencidos(titulos, ORIGEM_RECEBER, contaReceber.listar(null, null), hoje);

        titulos.sort(Comparator.comparing(TituloVencidoResponse::vencimento));

        BigDecimal totalPagar = titulos.stream()
                .filter(t -> ORIGEM_PAGAR.equals(t.origem()))
                .map(TituloVencidoResponse::saldoDevedor)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalReceber = titulos.stream()
                .filter(t -> ORIGEM_RECEBER.equals(t.origem()))
                .map(TituloVencidoResponse::saldoDevedor)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new InadimplenciaResponse(hoje, totalPagar, totalReceber, titulos);
    }

    private void adicionarVencidos(List<TituloVencidoResponse> destino, String origem,
                                   List<TituloResponse> titulos, LocalDate hoje) {
        for (TituloResponse c : validos(titulos)) {
            if (emAbertoEVencido(c)) {
                destino.add(new TituloVencidoResponse(
                        origem, c.numeroTitulo(), c.pessoaNome(),
                        c.vencimento(), ChronoUnit.DAYS.between(c.vencimento(), hoje),
                        valorOuZero(c.saldoDevedor())));
            }
        }
    }

    // ------------------------------------------------------------------
    // Apoio
    // ------------------------------------------------------------------

    /**
     * Titulos validos para os relatorios: todos, menos os CANCELADOS.
     *
     * CORRECAO EM RELACAO AO MONOLITO: la o resumo contava os titulos
     * cancelados na quantidade, no valor total e no saldo projetado, como se
     * ainda fossem entrar ou sair. Um titulo cancelado nao e mais uma
     * obrigacao, entao aqui ele sai de todos os totais (resumo e por
     * categoria). Na inadimplencia o monolito ja nao o incluia (CANCELADA nao
     * e situacao em aberto); o filtro ali so deixa isso explicito.
     */
    private List<TituloResponse> validos(List<TituloResponse> titulos) {
        if (titulos == null) {
            return List.of();
        }
        return titulos.stream()
                .filter(Objects::nonNull)
                .filter(t -> !CANCELADA.equals(t.situacao()))
                .toList();
    }

    private boolean emAbertoEVencido(TituloResponse c) {
        return c.situacao() != null
                && SITUACOES_EM_ABERTO.contains(c.situacao())
                && c.vencimento() != null
                && c.vencimento().isBefore(LocalDate.now());
    }

    private <T> BigDecimal soma(List<T> itens, Function<T, BigDecimal> campo) {
        return itens.stream().map(campo).map(this::valorOuZero).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal valorOuZero(BigDecimal valor) {
        return valor != null ? valor : BigDecimal.ZERO;
    }
}
