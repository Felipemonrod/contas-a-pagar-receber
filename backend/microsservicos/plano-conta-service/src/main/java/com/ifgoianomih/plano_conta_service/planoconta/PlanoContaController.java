package com.ifgoianomih.plano_conta_service.planoconta;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.github.resilience4j.ratelimiter.annotation.RateLimiter;

import com.ifgoianomih.plano_conta_service.planoconta.PlanoContaDtos.PlanoContaItemResponse;
import com.ifgoianomih.plano_conta_service.planoconta.PlanoContaDtos.PlanoContaRequest;
import com.ifgoianomih.plano_conta_service.planoconta.PlanoContaDtos.PlanoContaResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/plano-contas")
public class PlanoContaController {

    private final PlanoContaService service;

    public PlanoContaController(PlanoContaService service) {
        this.service = service;
    }

    @GetMapping
    public List<PlanoContaResponse> listarArvore() {
        return service.listarArvore();
    }

    @GetMapping("/analiticas")
    public List<PlanoContaItemResponse> listarAnaliticas() {
        return service.listarAnaliticas();
    }

    @GetMapping("/{id}")
    public PlanoContaResponse buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    /**
     * RateLimiter (Aula 14): limita quantas contas entram por ciclo de
     * tempo, impedindo a insercao em massa. Acima do limite: 429.
     */
    @PostMapping
    @RateLimiter(name = "insercao")
    public ResponseEntity<PlanoContaResponse> criar(@RequestBody @Valid PlanoContaRequest req) {
        PlanoContaResponse criada = service.criar(req);
        return ResponseEntity.created(URI.create("/api/plano-contas/" + criada.id())).body(criada);
    }

    @PutMapping("/{id}")
    public PlanoContaResponse alterar(@PathVariable Long id, @RequestBody @Valid PlanoContaRequest req) {
        return service.alterar(id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
