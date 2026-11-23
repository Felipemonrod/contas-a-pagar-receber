package com.ifgoianomih.pessoa_service.pessoa;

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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.github.resilience4j.ratelimiter.annotation.RateLimiter;

import com.ifgoianomih.pessoa_service.pessoa.PessoaDtos.PessoaRequest;
import com.ifgoianomih.pessoa_service.pessoa.PessoaDtos.PessoaResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/pessoas")
public class PessoaController {

    private final PessoaService service;

    public PessoaController(PessoaService service) {
        this.service = service;
    }

    @GetMapping
    public List<PessoaResponse> listar(@RequestParam(required = false) String nome,
                                       @RequestParam(required = false) String papel) {
        return service.listar(nome, papel);
    }

    @GetMapping("/{id}")
    public PessoaResponse buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    /**
     * RateLimiter (Aula 14): limita quantos cadastros entram por ciclo de
     * tempo, para impedir a insercao em massa de dados. Quando o limite
     * estoura, o Resilience4j lanca RequestNotPermitted, que o
     * ApiExceptionHandler traduz para HTTP 429.
     */
    @PostMapping
    @RateLimiter(name = "cadastro")
    public ResponseEntity<PessoaResponse> cadastrar(@RequestBody @Valid PessoaRequest req) {
        PessoaResponse criada = service.cadastrar(req);
        return ResponseEntity.created(URI.create("/api/pessoas/" + criada.id())).body(criada);
    }

    @PutMapping("/{id}")
    public PessoaResponse alterar(@PathVariable Long id, @RequestBody @Valid PessoaRequest req) {
        return service.alterar(id, req);
    }

    @DeleteMapping("/{id}")
    public PessoaResponse inativar(@PathVariable Long id) {
        return service.inativar(id);
    }
}
