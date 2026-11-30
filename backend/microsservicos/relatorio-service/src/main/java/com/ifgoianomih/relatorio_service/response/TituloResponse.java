package com.ifgoianomih.relatorio_service.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonAlias;

public record TituloResponse(
        Long id,
        String numeroTitulo,
        Long pessoaId,
        String pessoaNome,
        String situacao,
        BigDecimal valor,
        @JsonAlias({"totalPago", "totalRecebido"}) BigDecimal totalQuitado,
        BigDecimal saldoDevedor,
        LocalDate vencimento,
        List<RateioResponse> rateios) {

    public record RateioResponse(Long planoContaId, String categoria, BigDecimal valor) {}
}
