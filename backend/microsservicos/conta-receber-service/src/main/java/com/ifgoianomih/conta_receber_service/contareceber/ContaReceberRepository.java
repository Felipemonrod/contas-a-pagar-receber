package com.ifgoianomih.conta_receber_service.contareceber;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ContaReceberRepository extends JpaRepository<ContaReceber, Long> {

    Optional<ContaReceber> findByNumeroTitulo(String numeroTitulo);

    boolean existsByNumeroTitulo(String numeroTitulo);

    List<ContaReceber> findByVencimentoBetweenOrderByVencimento(LocalDate de, LocalDate ate);

    List<ContaReceber> findBySituacaoCodigoAndVencimentoBetweenOrderByVencimento(
            String situacao, LocalDate de, LocalDate ate);

    List<ContaReceber> findBySituacaoCodigoOrderByVencimento(String situacao);

    List<ContaReceber> findByPessoaIdOrderByVencimento(Long pessoaId);

    List<ContaReceber> findBySituacaoCodigoAndVencimentoBefore(String situacao, LocalDate data);
}
