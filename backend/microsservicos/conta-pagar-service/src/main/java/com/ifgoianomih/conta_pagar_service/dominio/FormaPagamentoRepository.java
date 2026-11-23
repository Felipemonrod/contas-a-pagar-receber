package com.ifgoianomih.conta_pagar_service.dominio;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface FormaPagamentoRepository extends JpaRepository<FormaPagamento, Long> {

    Optional<FormaPagamento> findByCodigo(String codigo);
}
