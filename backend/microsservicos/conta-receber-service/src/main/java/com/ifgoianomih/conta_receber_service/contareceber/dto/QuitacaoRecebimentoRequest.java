package com.ifgoianomih.conta_receber_service.contareceber.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record QuitacaoRecebimentoRequest(

        @NotNull(message = "A data do recebimento e obrigatoria")
        LocalDate dataRecebimento,

        @NotBlank(message = "A forma de recebimento e obrigatoria")
        String formaPagamento,

        @DecimalMin(value = "0.01", message = "O valor pago deve ser maior que zero")
        BigDecimal valorRecebido,

        String observacao) {
}
