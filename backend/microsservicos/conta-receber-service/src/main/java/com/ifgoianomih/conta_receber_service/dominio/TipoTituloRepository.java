package com.ifgoianomih.conta_receber_service.dominio;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TipoTituloRepository extends JpaRepository<TipoTitulo, Long> {

    Optional<TipoTitulo> findByCodigo(String codigo);
}
