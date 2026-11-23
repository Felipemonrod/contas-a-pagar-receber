package com.ifgoianomih.conta_receber_service.banco;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ContaCorrenteRepository extends JpaRepository<ContaCorrente, Long> {

    List<ContaCorrente> findByAgenciaIdOrderByNumero(Long agenciaId);

    List<ContaCorrente> findByAtivaTrueOrderByNumero();

    boolean existsByAgenciaIdAndNumero(Long agenciaId, String numero);
}
