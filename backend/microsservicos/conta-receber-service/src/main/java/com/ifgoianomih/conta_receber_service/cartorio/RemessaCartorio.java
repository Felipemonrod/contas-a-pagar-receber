package com.ifgoianomih.conta_receber_service.cartorio;

import java.time.LocalDate;

import com.ifgoianomih.conta_receber_service.contareceber.ContaReceber;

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
@Table(name = "remessa_cartorio")
@Getter
@Setter
public class RemessaCartorio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "cartorio_id", nullable = false)
    private Cartorio cartorio;

    @OneToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "conta_receber_id", nullable = false, unique = true)
    private ContaReceber contaReceber;

    @Column(name = "data_remessa", nullable = false)
    private LocalDate dataRemessa;

    @Column(name = "data_protesto")
    private LocalDate dataProtesto;

    @Column(name = "data_baixa")
    private LocalDate dataBaixa;

    @Column(length = 255)
    private String observacao;

    public String situacao() {
        if (dataBaixa != null) {
            return "BAIXADA";
        }
        if (dataProtesto != null) {
            return "PROTESTADA";
        }
        return "ENVIADA";
    }
}
