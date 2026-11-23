package com.ifgoianomih.conta_pagar_service.contapagar;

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

/**
 * RELACIONAMENTO N:N entre conta a pagar e plano de contas.
 *
 * Um titulo pode ser rateado entre varias categorias (uma fatura de energia
 * dividida entre Administrativo e Producao) e uma categoria recebe rateio de
 * varios titulos. Como o relacionamento tem um atributo proprio - o valor
 * rateado - ele vira uma entidade, e nao um simples @ManyToMany.
 *
 * A dupla (conta, categoria) nao se repete: a restricao de unicidade esta
 * no banco (uk_rateio_cp).
 */
@Entity
@Table(name = "rateio_conta_pagar",
       uniqueConstraints = @UniqueConstraint(
               name = "uk_rateio_cp", columnNames = {"conta_pagar_id", "plano_conta_id"}))
@Getter
@Setter
public class RateioContaPagar {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conta_pagar_id", nullable = false)
    private ContaPagar contaPagar;

    /*
     * A categoria mora no plano-conta-service. Guarda o id e o rotulo
     * ("21.03 - Energia Eletrica") copiado no momento do rateio, que e o
     * texto que a resposta da API sempre devolveu no campo "categoria".
     */
    @Column(name = "plano_conta_id", nullable = false)
    private Long planoContaId;

    @Column(name = "categoria", nullable = false, length = 90)
    private String categoria;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal valor;
}
