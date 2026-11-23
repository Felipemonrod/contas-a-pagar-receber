package com.ifgoianomih.conta_pagar_service.despesa;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ifgoianomih.conta_pagar_service.contapagar.ContaPagar;
import com.ifgoianomih.conta_pagar_service.contapagar.ContaPagarService;
import com.ifgoianomih.conta_pagar_service.contapagar.dto.ContaPagarRequest;
import com.ifgoianomih.conta_pagar_service.contapagar.dto.RateioRequest;
import com.ifgoianomih.conta_pagar_service.despesa.DespesaDtos.DespesaRequest;
import com.ifgoianomih.conta_pagar_service.despesa.DespesaDtos.DespesaResponse;
import com.ifgoianomih.conta_pagar_service.despesa.DespesaDtos.GerarTituloRequest;
import com.ifgoianomih.conta_pagar_service.integracao.PlanoContaIntegracao;
import com.ifgoianomih.conta_pagar_service.response.PlanoContaResponse;
import com.ifgoianomih.conta_pagar_service.shared.exception.NegocioException;
import com.ifgoianomih.conta_pagar_service.shared.exception.RecursoNaoEncontradoException;

/**
 * Despesas previstas (livro, cap. 3 p. 51 e 54-55).
 *
 * RN03: a despesa e cadastrada antes, com valor previsto e previsao de
 * pagamento. Quando a fatura chega, ela vira um titulo a pagar com o valor
 * e o vencimento reais - que raramente batem com a previsao.
 */
@Service
@Transactional(readOnly = true)
public class DespesaService {

    private static final String TIPO_PADRAO = "OUTROS";

    private final DespesaRepository repository;
    private final PlanoContaIntegracao planoContaIntegracao;
    private final ContaPagarService contaPagarService;

    public DespesaService(DespesaRepository repository,
                          PlanoContaIntegracao planoContaIntegracao,
                          ContaPagarService contaPagarService) {
        this.repository = repository;
        this.planoContaIntegracao = planoContaIntegracao;
        this.contaPagarService = contaPagarService;
    }

    // ------------------------------------------------------------------
    // Consultas
    // ------------------------------------------------------------------

    public List<DespesaResponse> listar(Boolean somentePrevistas, LocalDate de, LocalDate ate) {
        List<Despesa> despesas;

        if (Boolean.TRUE.equals(somentePrevistas)) {
            despesas = repository.findByContaPagarIsNullOrderByPrevisaoPagamento();
        } else if (de != null && ate != null) {
            despesas = repository.findByPrevisaoPagamentoBetweenOrderByPrevisaoPagamento(de, ate);
        } else {
            despesas = repository.findAll();
        }
        return despesas.stream().map(this::paraResposta).toList();
    }

    public DespesaResponse buscar(Long id) {
        return paraResposta(carregar(id));
    }

    private Despesa carregar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Despesa", id));
    }

    // ------------------------------------------------------------------
    // Manutencao da previsao
    // ------------------------------------------------------------------

    @Transactional
    public DespesaResponse cadastrar(DespesaRequest req) {
        Despesa despesa = new Despesa();
        preencher(despesa, req);
        despesa.setDataLancamento(LocalDate.now());
        return paraResposta(repository.save(despesa));
    }

    @Transactional
    public DespesaResponse alterar(Long id, DespesaRequest req) {
        Despesa despesa = carregar(id);

        if (despesa.realizada()) {
            throw new NegocioException(
                    "A despesa '%s' ja gerou o titulo %s e nao pode mais ser alterada."
                            .formatted(despesa.getDescricao(), despesa.getContaPagar().getNumeroTitulo()));
        }

        preencher(despesa, req);
        return paraResposta(repository.save(despesa));
    }

    @Transactional
    public void excluir(Long id) {
        Despesa despesa = carregar(id);

        if (despesa.realizada()) {
            throw new NegocioException(
                    "A despesa '%s' ja gerou um titulo e nao pode ser excluida."
                            .formatted(despesa.getDescricao()));
        }
        repository.delete(despesa);
    }

    private void preencher(Despesa despesa, DespesaRequest req) {
        // A categoria mora no plano-conta-service: consulta via REST.
        PlanoContaResponse categoria = planoContaIntegracao.buscar(req.planoContaId());

        // RN01: conta consolidada nao recebe lancamento.
        if (!categoria.aceitaLancamento()) {
            throw new NegocioException(
                    "A categoria '%s' e consolidada e nao aceita lancamento.".formatted(categoria.descricao()));
        }

        despesa.setPlanoContaId(categoria.id());
        despesa.setCategoria(categoria.rotulo());
        despesa.setDescricao(req.descricao());
        despesa.setValorPrevisto(req.valorPrevisto());
        despesa.setPrevisaoPagamento(req.previsaoPagamento());
    }

    // ------------------------------------------------------------------
    // RN03: a previsao vira titulo
    // ------------------------------------------------------------------

    /**
     * Gera o titulo a pagar correspondente a esta despesa, com o valor e o
     * vencimento reais da fatura.
     *
     * O rateio vai integralmente para a categoria da despesa - e ela que
     * define onde o gasto entra no plano de contas.
     */
    @Transactional
    public DespesaResponse gerarTitulo(Long id, GerarTituloRequest req) {
        Despesa despesa = carregar(id);

        if (despesa.realizada()) {
            throw new NegocioException(
                    "A despesa '%s' ja gerou o titulo %s."
                            .formatted(despesa.getDescricao(), despesa.getContaPagar().getNumeroTitulo()));
        }

        ContaPagarRequest pedido = new ContaPagarRequest(
                req.numeroTitulo(),
                req.pessoaId(),
                req.tipoTitulo() != null ? req.tipoTitulo() : TIPO_PADRAO,
                req.valor(),
                req.emissao(),
                req.vencimento(),
                null,   // desconto e negociado no titulo, nao na previsao
                null,
                null,
                "Gerado a partir da despesa: " + despesa.getDescricao(),
                List.of(new RateioRequest(despesa.getPlanoContaId(), req.valor())));

        // Reusa a regra de lancamento inteira, inclusive a RN04 (a pessoa
        // precisa estar cadastrada como fornecedor).
        ContaPagar titulo = contaPagarService.lancarTitulo(pedido);
        despesa.setContaPagar(titulo);

        return paraResposta(repository.save(despesa));
    }

    private DespesaResponse paraResposta(Despesa d) {
        return new DespesaResponse(
                d.getId(),
                d.getPlanoContaId(),
                d.getCategoria(),
                d.getDescricao(),
                d.getValorPrevisto(),
                d.getDataLancamento(),
                d.getPrevisaoPagamento(),
                d.realizada(),
                d.realizada() ? d.getContaPagar().getId() : null,
                d.realizada() ? d.getContaPagar().getNumeroTitulo() : null);
    }
}
