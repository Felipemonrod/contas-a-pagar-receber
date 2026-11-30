package com.ifgoianomih.conta_receber_service.cheque;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.ifgoianomih.conta_receber_service.banco.ContaCorrente;
import com.ifgoianomih.conta_receber_service.contareceber.ContaReceber;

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
@Table(name = "cheque_pre_datado",
       uniqueConstraints = @UniqueConstraint(
               name = "uk_cheque_conta_numero",
               columnNames = {"conta_corrente_id", "numero_cheque"}))
@Getter
@Setter
public class ChequePreDatado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "numero_cheque", nullable = false, length = 10)
    private String numeroCheque;

    @Column(name = "pessoa_id", nullable = false)
    private Long pessoaId;

    @Column(name = "pessoa_nome", nullable = false, length = 100)
    private String pessoaNome;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "conta_corrente_id", nullable = false)
    private ContaCorrente contaCorrente;

    @Column(nullable = false)
    private LocalDate emissao;

    @Column(nullable = false)
    private LocalDate deposito;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal valor;

    @Column(nullable = false, length = 20)
    private String situacao = "EM_CARTEIRA";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conta_receber_id")
    private ContaReceber contaReceber;

    @Column(length = 80)
    private String descricao;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm = LocalDateTime.now();

    public boolean vencido() {
        return "EM_CARTEIRA".equals(situacao) && deposito.isBefore(LocalDate.now());
    }
}
