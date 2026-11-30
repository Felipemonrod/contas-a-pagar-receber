package com.ifgoianomih.relatorio_service.relatorio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class RelatorioDtos {

    private RelatorioDtos() {}

    public record ResumoFinanceiroResponse(
            LocalDate de,
            LocalDate ate,
            PosicaoResponse contasAPagar,
            PosicaoResponse contasAReceber,
            BigDecimal saldoProjetado,
            BigDecimal saldoRealizado) {
    }

    public record PosicaoResponse(
            int quantidadeTitulos,
            BigDecimal valorTotal,
            BigDecimal valorQuitado,
            BigDecimal saldoEmAberto,
            int quantidadeVencidos,
            BigDecimal valorVencido) {
    }

    public record TotalPorCategoriaResponse(
            String codigo,
            String descricao,
            BigDecimal totalAPagar,
            BigDecimal totalAReceber) {
    }

    public record TituloVencidoResponse(
            String origem,
            String numeroTitulo,
            String pessoa,
            LocalDate vencimento,
            long diasAtraso,
            BigDecimal saldoDevedor) {
    }

    public record InadimplenciaResponse(
            LocalDate posicaoEm,
            BigDecimal totalAPagarVencido,
            BigDecimal totalAReceberVencido,
            List<TituloVencidoResponse> titulos) {
    }
}
