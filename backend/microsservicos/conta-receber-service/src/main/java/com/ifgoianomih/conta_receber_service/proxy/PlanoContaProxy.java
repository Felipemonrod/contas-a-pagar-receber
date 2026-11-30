package com.ifgoianomih.conta_receber_service.proxy;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.ifgoianomih.conta_receber_service.response.PlanoContaResponse;

@FeignClient(name = "plano-conta-service")
public interface PlanoContaProxy {

    @GetMapping("/api/plano-contas/{id}")
    PlanoContaResponse buscar(@PathVariable("id") Long id);
}
