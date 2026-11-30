package com.ifgoianomih.conta_receber_service.banco;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "conta_corrente",
       uniqueConstraints = @UniqueConstraint(
               name = "uk_conta_corrente_agencia_numero", columnNames = {"agencia_id", "numero"}))
@Getter
@Setter
public class ContaCorrente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "agencia_id", nullable = false)
    private Agencia agencia;

    @Column(nullable = false, length = 15)
    private String numero;

    @Column(nullable = false, length = 20)
    private String tipo = "CORRENTE";

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal limite = BigDecimal.ZERO;

    @Column(nullable = false)
    private Boolean ativa = true;

    public String identificacao() {
        return "%s / %s / %s".formatted(agencia.getBanco().getCodigo(), agencia.getNumero(), numero);
    }
}
