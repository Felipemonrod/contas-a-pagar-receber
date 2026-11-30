package com.ifgoianomih.conta_receber_service.proxy;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.ifgoianomih.conta_receber_service.response.PessoaResponse;

@FeignClient(name = "pessoa-service")
public interface PessoaProxy {

    @GetMapping("/api/pessoas/{id}")
    PessoaResponse buscar(@PathVariable("id") Long id);
}
