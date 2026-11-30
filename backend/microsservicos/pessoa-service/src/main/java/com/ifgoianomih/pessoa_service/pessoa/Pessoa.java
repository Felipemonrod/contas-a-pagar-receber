package com.ifgoianomih.pessoa_service.pessoa;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

import com.ifgoianomih.pessoa_service.dominio.Papel;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "pessoa")
@Getter
@Setter
public class Pessoa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nome;

    @Column(nullable = false, unique = true, length = 18)
    private String documento;

    @Column(name = "inscricao_estadual", length = 15)
    private String inscricaoEstadual;

    @Column(length = 80)
    private String email;

    @Column(length = 50)
    private String contato;

    @Column(nullable = false)
    private Boolean ativo = true;

@Column(name = "condicao_pagamento", length = 20)
    private String condicaoPagamento;

    @Column(name = "desconto_negociado", length = 20)
    private String descontoNegociado;

    @Column(name = "prazo_entrega_dias")
    private Integer prazoEntregaDias;

    @Column(length = 50)
    private String vendedor;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm = LocalDateTime.now();

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "pessoa_papel",
            joinColumns = @JoinColumn(name = "pessoa_id"),
            inverseJoinColumns = @JoinColumn(name = "papel_id"))
    private Set<Papel> papeis = new LinkedHashSet<>();

    @OneToMany(mappedBy = "pessoa", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private Set<Endereco> enderecos = new LinkedHashSet<>();

    @OneToMany(mappedBy = "pessoa", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private Set<Telefone> telefones = new LinkedHashSet<>();

    public void adicionarEndereco(Endereco endereco) {
        endereco.setPessoa(this);
        this.enderecos.add(endereco);
    }

    public void adicionarTelefone(Telefone telefone) {
        telefone.setPessoa(this);
        this.telefones.add(telefone);
    }

    public boolean temPapel(String codigo) {
        return papeis.stream().anyMatch(p -> p.getCodigo().equals(codigo));
    }
}
