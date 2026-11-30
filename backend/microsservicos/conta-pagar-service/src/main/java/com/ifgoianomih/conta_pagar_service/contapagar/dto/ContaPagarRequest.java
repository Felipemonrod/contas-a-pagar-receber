package com.ifgoianomih.conta_pagar_service.contapagar.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ContaPagarRequest(

        @NotBlank(message = "O numero do titulo e obrigatorio")
        @Size(max = 20, message = "O numero do titulo deve ter no maximo 20 caracteres")
        String numeroTitulo,

        @NotNull(message = "O fornecedor e obrigatorio")
        Long pessoaId,

        @NotBlank(message = "O tipo do titulo e obrigatorio")
        String tipoTitulo,

        @NotNull(message = "O valor e obrigatorio")
        @DecimalMin(value = "0.01", message = "O valor deve ser maior que zero")
        BigDecimal valor,

        @NotNull(message = "A data de emissao e obrigatoria")
        LocalDate emissao,

        @NotNull(message = "A data de vencimento e obrigatoria")
        LocalDate vencimento,

        BigDecimal desconto,

        LocalDate validadeDesconto,

        BigDecimal acrescimoDia,

        @Size(max = 255)
        String observacao,

        @Valid
        List<RateioRequest> rateios) {
}
