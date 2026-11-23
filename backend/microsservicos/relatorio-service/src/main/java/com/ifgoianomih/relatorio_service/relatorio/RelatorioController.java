package com.ifgoianomih.relatorio_service.relatorio;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ifgoianomih.relatorio_service.relatorio.RelatorioDtos.InadimplenciaResponse;
import com.ifgoianomih.relatorio_service.relatorio.RelatorioDtos.ResumoFinanceiroResponse;
import com.ifgoianomih.relatorio_service.relatorio.RelatorioDtos.TotalPorCategoriaResponse;

import io.github.resilience4j.bulkhead.annotation.Bulkhead;

/**
 * Mesmos endpoints, parametros e JSON do monolito: o front-end nao muda.
 *
 * Bulkhead "consulta" (Aula 14) nos tres: cada relatorio faz duas chamadas
 * remotas e agrega listas inteiras, entao sao as operacoes mais pesadas.
 * Limitar quantos rodam ao mesmo tempo evita que uma rajada de relatorios
 * prenda todas as threads e sobrecarregue os servicos de origem. Acima do
 * limite a resposta e 503 imediato (ver ApiExceptionHandler).
 */
@RestController
@RequestMapping("/api/relatorios")
public class RelatorioController {

    private final RelatorioService service;

    public RelatorioController(RelatorioService service) {
        this.service = service;
    }

    @GetMapping("/resumo")
    @Bulkhead(name = "consulta", type = Bulkhead.Type.SEMAPHORE)
    public ResumoFinanceiroResponse resumo(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate) {
        return service.resumo(de, ate);
    }

    @GetMapping("/por-categoria")
    @Bulkhead(name = "consulta", type = Bulkhead.Type.SEMAPHORE)
    public List<TotalPorCategoriaResponse> porCategoria(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate) {
        return service.porCategoria(de, ate);
    }

    @GetMapping("/inadimplencia")
    @Bulkhead(name = "consulta", type = Bulkhead.Type.SEMAPHORE)
    public InadimplenciaResponse inadimplencia() {
        return service.inadimplencia();
    }
}
