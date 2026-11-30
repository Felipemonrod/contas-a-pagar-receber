package com.ifgoianomih.conta_pagar_service.despesa;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DespesaRepository extends JpaRepository<Despesa, Long> {

    List<Despesa> findByContaPagarIsNullOrderByPrevisaoPagamento();

    List<Despesa> findByPrevisaoPagamentoBetweenOrderByPrevisaoPagamento(LocalDate de, LocalDate ate);
}
