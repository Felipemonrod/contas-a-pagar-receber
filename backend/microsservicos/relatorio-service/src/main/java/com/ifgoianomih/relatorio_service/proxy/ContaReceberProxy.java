package com.ifgoianomih.relatorio_service.proxy;

import java.time.LocalDate;
import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.ifgoianomih.relatorio_service.response.TituloResponse;

/**
 * PADRAO PROXY - cliente Feign do conta-receber-service (Aula 11).
 *
 * Sem "url" na anotacao: o endereco vem do Eureka pelo nome. Parametro
 * nulo nao vai na URL, entao listar(null, null) devolve todos os titulos.
 *
 * Nao use esta interface direto: passe pela ContaReceberIntegracao, que
 * coloca Retry e Circuit Breaker em volta da chamada.
 */
@FeignClient(name = "conta-receber-service")
public interface ContaReceberProxy {

    @GetMapping("/api/contas-receber")
    List<TituloResponse> listar(
            @RequestParam(value = "de", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam(value = "ate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate);
}
