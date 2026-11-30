package com.ifgoianomih.conta_receber_service.contareceber.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

public record RateioRecebimentoRequest(

        @NotNull(message = "A categoria e obrigatoria")
        Long planoContaId,

        @NotNull(message = "O valor do rateio e obrigatorio")
        @DecimalMin(value = "0.01", message = "O valor do rateio deve ser maior que zero")
        BigDecimal valor) {
}
