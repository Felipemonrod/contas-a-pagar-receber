package com.ifgoianomih.relatorio_service.proxy;

import java.time.LocalDate;
import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.ifgoianomih.relatorio_service.response.TituloResponse;

@FeignClient(name = "conta-receber-service")
public interface ContaReceberProxy {

    @GetMapping("/api/contas-receber")
    List<TituloResponse> listar(
            @RequestParam(value = "de", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam(value = "ate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate);
}
