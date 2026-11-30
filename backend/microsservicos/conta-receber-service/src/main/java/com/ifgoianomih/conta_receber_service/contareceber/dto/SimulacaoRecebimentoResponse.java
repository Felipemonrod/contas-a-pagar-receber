package com.ifgoianomih.conta_receber_service.contareceber.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SimulacaoRecebimentoResponse(
        LocalDate dataSimulada,
        BigDecimal valorOriginal,
        BigDecimal descontoAplicado,
        BigDecimal acrescimoAplicado,
        BigDecimal valorDevido) {
}
