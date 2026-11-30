package com.ifgoianomih.conta_pagar_service.contapagar;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ContaPagarRepository extends JpaRepository<ContaPagar, Long> {

    Optional<ContaPagar> findByNumeroTitulo(String numeroTitulo);

    boolean existsByNumeroTitulo(String numeroTitulo);

    List<ContaPagar> findByVencimentoBetweenOrderByVencimento(LocalDate de, LocalDate ate);

    List<ContaPagar> findBySituacaoCodigoAndVencimentoBetweenOrderByVencimento(
            String situacao, LocalDate de, LocalDate ate);

    List<ContaPagar> findBySituacaoCodigoOrderByVencimento(String situacao);

    List<ContaPagar> findByPessoaIdOrderByVencimento(Long pessoaId);

    List<ContaPagar> findBySituacaoCodigoAndVencimentoBefore(String situacao, LocalDate data);
}
