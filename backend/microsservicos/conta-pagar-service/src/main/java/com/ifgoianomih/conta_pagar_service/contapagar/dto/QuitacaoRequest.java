package com.ifgoianomih.conta_pagar_service.contapagar.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record QuitacaoRequest(

        @NotNull(message = "A data do pagamento e obrigatoria")
        LocalDate dataPagamento,

        @NotBlank(message = "A forma de pagamento e obrigatoria")
        String formaPagamento,

        @DecimalMin(value = "0.01", message = "O valor pago deve ser maior que zero")
        BigDecimal valorPago,

        String observacao) {
}
