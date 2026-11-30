package com.ifgoianomih.conta_pagar_service.despesa;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.ifgoianomih.conta_pagar_service.contapagar.ContaPagar;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "despesa")
@Getter
@Setter
public class Despesa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "plano_conta_id", nullable = false)
    private Long planoContaId;

    @Column(name = "categoria", nullable = false, length = 90)
    private String categoria;

    @Column(nullable = false, length = 80)
    private String descricao;

    @Column(name = "valor_previsto", nullable = false, precision = 14, scale = 2)
    private BigDecimal valorPrevisto;

    @Column(name = "data_lancamento", nullable = false)
    private LocalDate dataLancamento = LocalDate.now();

    @Column(name = "previsao_pagamento", nullable = false)
    private LocalDate previsaoPagamento;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conta_pagar_id", unique = true)
    private ContaPagar contaPagar;

    public boolean realizada() {
        return contaPagar != null;
    }
}
