package com.ifgoianomih.contas_pagar.contapagar.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SimulacaoQuitacaoResponse(
        LocalDate dataSimulada,
        BigDecimal valorOriginal,
        BigDecimal descontoAplicado,
        BigDecimal acrescimoAplicado,
        BigDecimal valorDevido) {
}
