package com.ifgoianomih.conta_receber_service.contareceber;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;

import com.ifgoianomih.conta_receber_service.contareceber.dto.ContaReceberRequest;
import com.ifgoianomih.conta_receber_service.contareceber.dto.ContaReceberResponse;
import com.ifgoianomih.conta_receber_service.contareceber.dto.QuitacaoRecebimentoRequest;
import com.ifgoianomih.conta_receber_service.contareceber.dto.SimulacaoRecebimentoResponse;

import jakarta.validation.Valid;

/**
 * Camada de entrada HTTP. Nao contem regra de negocio: recebe, delega ao
 * service e devolve o DTO de resposta.
 */
@RestController
@RequestMapping("/api/contas-receber")
public class ContaReceberController {

    private final ContaReceberService service;

    public ContaReceberController(ContaReceberService service) {
        this.service = service;
    }

    /**
     * Bulkhead (Aula 14): no maximo N consultas executando AO MESMO TEMPO.
     * A consulta por periodo pode varrer muitos titulos; se muitas chegarem
     * juntas, as excedentes recebem 503 na hora, em vez de todas disputarem
     * o banco e deixarem o servico lento para todo mundo.
     */
    @GetMapping
    @Bulkhead(name = "consulta", type = Bulkhead.Type.SEMAPHORE)
    public List<ContaReceberResponse> listar(
            @RequestParam(required = false) String situacao,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate) {
        return service.listar(situacao, de, ate);
    }

    @GetMapping("/{id}")
    public ContaReceberResponse buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @GetMapping("/inadimplentes")
    public List<ContaReceberResponse> inadimplentes() {
        return service.inadimplentes();
    }

    /**
     * RateLimiter (Aula 14): limita quantas insercoes entram por ciclo de
     * tempo, impedindo a insercao em massa de titulos. Acima do limite: 429.
     */
    @PostMapping
    @RateLimiter(name = "insercao")
    public ResponseEntity<ContaReceberResponse> lancar(@RequestBody @Valid ContaReceberRequest req) {
        ContaReceberResponse criada = service.lancar(req);
        return ResponseEntity.created(URI.create("/api/contas-receber/" + criada.id())).body(criada);
    }

    @PutMapping("/{id}")
    public ContaReceberResponse alterar(@PathVariable Long id, @RequestBody @Valid ContaReceberRequest req) {
        return service.alterar(id, req);
    }

    @GetMapping("/{id}/simulacao")
    public SimulacaoRecebimentoResponse simular(
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data) {
        return service.simular(id, data);
    }

    /** Registrar recebimento tambem e insercao: mesma cota do lancamento. */
    @PostMapping("/{id}/recebimento")
    @RateLimiter(name = "insercao")
    public ContaReceberResponse quitar(@PathVariable Long id, @RequestBody @Valid QuitacaoRecebimentoRequest req) {
        return service.quitar(id, req);
    }

    @DeleteMapping("/{id}")
    public ContaReceberResponse cancelar(@PathVariable Long id) {
        return service.cancelar(id);
    }

    @PostMapping("/atualizar-vencidas")
    public ResponseEntity<String> atualizarVencidas() {
        int total = service.atualizarVencidas();
        return ResponseEntity.ok(total + " titulo(s) marcado(s) como vencido(s).");
    }
}
