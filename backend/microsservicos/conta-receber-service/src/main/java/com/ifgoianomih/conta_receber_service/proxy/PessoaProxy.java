package com.ifgoianomih.conta_receber_service.proxy;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.ifgoianomih.conta_receber_service.response.PessoaResponse;

/**
 * PADRAO PROXY - cliente Feign do pessoa-service (Aula 11).
 *
 * A interface parece uma chamada local, mas o Feign gera por tras uma
 * requisicao HTTP GET. Como nao ha "url" na anotacao, o endereco vem do
 * Eureka pelo nome "pessoa-service"; se houver duas instancias, o
 * balanceador de carga alterna entre elas.
 *
 * Nao use esta interface direto: passe pela PessoaIntegracao, que coloca
 * Retry e Circuit Breaker em volta da chamada.
 */
@FeignClient(name = "pessoa-service")
public interface PessoaProxy {

    @GetMapping("/api/pessoas/{id}")
    PessoaResponse buscar(@PathVariable("id") Long id);
}
