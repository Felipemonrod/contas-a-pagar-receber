package com.ifgoianomih.plano_conta_service.planoconta;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class PlanoContaDtos {

    private PlanoContaDtos() {}

    public record PlanoContaRequest(

            @NotBlank(message = "O codigo da conta e obrigatorio")
            @Size(max = 18, message = "O codigo deve ter no maximo 18 caracteres")
            String codigo,

            @NotBlank(message = "A descricao e obrigatoria")
            @Size(max = 60, message = "A descricao deve ter no maximo 60 caracteres")
            String descricao,

            String codigoSuperior,

            Boolean consolidada) {
    }

    public record PlanoContaResponse(
            Long id,
            String codigo,
            String descricao,
            Boolean consolidada,
            String codigoSuperior,
            List<PlanoContaResponse> subcontas) {
    }

    public record PlanoContaItemResponse(
            Long id,
            String codigo,
            String descricao,
            Boolean consolidada) {
    }
}
