package com.ifgoianomih.pessoa_service.pessoa;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PessoaRepository extends JpaRepository<Pessoa, Long> {

    Optional<Pessoa> findByDocumento(String documento);

    boolean existsByDocumento(String documento);

    List<Pessoa> findByNomeContainingIgnoreCaseOrderByNome(String nome);

    List<Pessoa> findByPapeisCodigoOrderByNome(String codigo);

    List<Pessoa> findByNomeContainingIgnoreCaseAndPapeisCodigoOrderByNome(String nome, String codigo);

    List<Pessoa> findByAtivoTrueOrderByNome();
}
