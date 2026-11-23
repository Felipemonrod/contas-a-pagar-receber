package com.ifgoianomih.conta_receber_service.contareceber;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ifgoianomih.conta_receber_service.contareceber.dto.ContaReceberRequest;
import com.ifgoianomih.conta_receber_service.contareceber.dto.ContaReceberResponse;
import com.ifgoianomih.conta_receber_service.contareceber.dto.QuitacaoRecebimentoRequest;
import com.ifgoianomih.conta_receber_service.contareceber.dto.RateioRecebimentoRequest;
import com.ifgoianomih.conta_receber_service.contareceber.dto.SimulacaoRecebimentoResponse;
import com.ifgoianomih.conta_receber_service.dominio.FormaPagamento;
import com.ifgoianomih.conta_receber_service.dominio.FormaPagamentoRepository;
import com.ifgoianomih.conta_receber_service.dominio.SituacaoConta;
import com.ifgoianomih.conta_receber_service.dominio.SituacaoContaRepository;
import com.ifgoianomih.conta_receber_service.dominio.Situacoes;
import com.ifgoianomih.conta_receber_service.dominio.TipoTitulo;
import com.ifgoianomih.conta_receber_service.dominio.TipoTituloRepository;
import com.ifgoianomih.conta_receber_service.integracao.PessoaIntegracao;
import com.ifgoianomih.conta_receber_service.integracao.PlanoContaIntegracao;
import com.ifgoianomih.conta_receber_service.response.PessoaResponse;
import com.ifgoianomih.conta_receber_service.response.PlanoContaResponse;
import com.ifgoianomih.conta_receber_service.shared.encargo.CalculadoraEncargos;
import com.ifgoianomih.conta_receber_service.shared.encargo.Encargos;
import com.ifgoianomih.conta_receber_service.shared.exception.NegocioException;
import com.ifgoianomih.conta_receber_service.shared.exception.RecursoNaoEncontradoException;

/**
 * PADRAO SERVICE LAYER: concentra as regras de negocio. O controller so
 * recebe e devolve HTTP; o repositorio so fala com o banco.
 *
 * Tambem funciona como FACADE: expoe operacoes simples ("lancar", "quitar")
 * sobre varios repositorios e sobre a calculadora de encargos.
 *
 * @Transactional garante que, se algo falhar no meio, nada e gravado pela
 * metade. E o Spring que cria a transacao, usando um PROXY em volta desta
 * classe.
 */
@Service
@Transactional(readOnly = true)
public class ContaReceberService {

    private static final String PAPEL_CLIENTE = "CLIENTE";

    private final ContaReceberRepository contaRepository;
    private final PessoaIntegracao pessoaIntegracao;
    private final PlanoContaIntegracao planoContaIntegracao;
    private final TipoTituloRepository tipoTituloRepository;
    private final SituacaoContaRepository situacaoRepository;
    private final FormaPagamentoRepository formaPagamentoRepository;
    private final CalculadoraEncargos calculadora;
    private final ContaReceberMapper mapper;

    public ContaReceberService(ContaReceberRepository contaRepository,
                             PessoaIntegracao pessoaIntegracao,
                             PlanoContaIntegracao planoContaIntegracao,
                             TipoTituloRepository tipoTituloRepository,
                             SituacaoContaRepository situacaoRepository,
                             FormaPagamentoRepository formaPagamentoRepository,
                             CalculadoraEncargos calculadora,
                             ContaReceberMapper mapper) {
        this.contaRepository = contaRepository;
        this.pessoaIntegracao = pessoaIntegracao;
        this.planoContaIntegracao = planoContaIntegracao;
        this.tipoTituloRepository = tipoTituloRepository;
        this.situacaoRepository = situacaoRepository;
        this.formaPagamentoRepository = formaPagamentoRepository;
        this.calculadora = calculadora;
        this.mapper = mapper;
    }

    // ------------------------------------------------------------------
    // Consultas
    // ------------------------------------------------------------------

    public List<ContaReceberResponse> listar(String situacao, LocalDate de, LocalDate ate) {
        if (situacao != null && de != null && ate != null) {
            return mapper.paraResposta(
                    contaRepository.findBySituacaoCodigoAndVencimentoBetweenOrderByVencimento(situacao, de, ate));
        }
        if (de != null && ate != null) {
            return mapper.paraResposta(contaRepository.findByVencimentoBetweenOrderByVencimento(de, ate));
        }
        if (situacao != null) {
            return mapper.paraResposta(contaRepository.findBySituacaoCodigoOrderByVencimento(situacao));
        }
        return mapper.paraResposta(contaRepository.findAll());
    }

    public ContaReceberResponse buscar(Long id) {
        return mapper.paraResposta(carregar(id));
    }

    /**
     * Uso interno: devolve a entidade gerenciada. So e chamado dentro de uma
     * transacao - por isso as colecoes (rateios, recebimentos) podem ser lidas.
     */
    private ContaReceber carregar(Long id) {
        return contaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Conta a receber", id));
    }

    /** Titulos vencidos e ainda em aberto. */
    public List<ContaReceberResponse> inadimplentes() {
        return mapper.paraResposta(
                contaRepository.findBySituacaoCodigoAndVencimentoBefore(Situacoes.ABERTA, LocalDate.now()));
    }

    // ------------------------------------------------------------------
    // Lancamento de titulo
    // ------------------------------------------------------------------

    @Transactional
    public ContaReceberResponse lancar(ContaReceberRequest req) {
        if (contaRepository.existsByNumeroTitulo(req.numeroTitulo())) {
            throw new NegocioException("Ja existe um titulo com o numero " + req.numeroTitulo() + ".");
        }
        if (req.vencimento().isBefore(req.emissao())) {
            throw new NegocioException("O vencimento nao pode ser anterior a emissao.");
        }

        PessoaResponse cliente = exigirPessoaComCliente(req.pessoaId());
        TipoTitulo tipo = exigirTipoTitulo(req.tipoTitulo());

        ContaReceber conta = new ContaReceber();
        conta.setNumeroTitulo(req.numeroTitulo());
        definirPessoa(conta, cliente);
        conta.setTipoTitulo(tipo);
        conta.setSituacao(situacao(Situacoes.ABERTA));
        conta.setValor(req.valor());
        conta.setEmissao(req.emissao());
        conta.setVencimento(req.vencimento());
        conta.setDesconto(ContaReceberMapper.ouZero(req.desconto()));
        conta.setValidadeDesconto(req.validadeDesconto());
        conta.setAcrescimoDia(ContaReceberMapper.ouZero(req.acrescimoDia()));
        conta.setObservacao(req.observacao());

        aplicarRateios(conta, req.rateios());

        return mapper.paraResposta(contaRepository.save(conta));
    }

    private void aplicarRateios(ContaReceber conta, List<RateioRecebimentoRequest> pedidos) {
        if (pedidos == null || pedidos.isEmpty()) {
            return;
        }

        BigDecimal somaRateio = BigDecimal.ZERO;

        for (RateioRecebimentoRequest pedido : pedidos) {
            // RN01 (livro, cap. 3, p. 48): conta consolidada agrupa outras
            // e nao recebe lancamento. Conferido no plano-conta-service.
            PlanoContaResponse categoria = exigirCategoriaAnalitica(pedido.planoContaId());

            RateioContaReceber rateio = new RateioContaReceber();
            rateio.setContaReceber(conta);
            rateio.setPlanoContaId(categoria.id());
            rateio.setCategoria(categoria.rotulo());
            rateio.setValor(pedido.valor());
            conta.getRateios().add(rateio);

            somaRateio = somaRateio.add(pedido.valor());
        }

        if (somaRateio.compareTo(conta.getValor()) != 0) {
            throw new NegocioException(
                    "A soma do rateio (%s) difere do valor do titulo (%s).".formatted(somaRateio, conta.getValor()));
        }
    }

    /**
     * Ajusta o rateio de um titulo que ja existe.
     *
     * Nao da para simplesmente limpar a colecao e reinserir: a tabela tem
     * restricao de unicidade por (titulo, categoria), e ao reenviar o mesmo
     * rateio o banco recusa a nova linha antes de a antiga ser removida.
     *
     * Entao as linhas que permanecem sao atualizadas no lugar, as que
     * sairam do pedido sao removidas e so as realmente novas sao criadas.
     */
    private void reconciliarRateios(ContaReceber conta, List<RateioRecebimentoRequest> pedidos) {
        List<RateioRecebimentoRequest> novos = pedidos != null ? pedidos : List.of();

        BigDecimal soma = novos.stream()
                .map(RateioRecebimentoRequest::valor)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (!novos.isEmpty() && soma.compareTo(conta.getValor()) != 0) {
            throw new NegocioException(
                    "A soma do rateio (%s) difere do valor do titulo (%s).".formatted(soma, conta.getValor()));
        }

        Set<Long> categoriasPedidas = novos.stream()
                .map(RateioRecebimentoRequest::planoContaId)
                .collect(Collectors.toSet());

        // Fora do pedido: remove (o orphanRemoval cuida do DELETE)
        conta.getRateios().removeIf(r -> !categoriasPedidas.contains(r.getPlanoContaId()));

        for (RateioRecebimentoRequest pedido : novos) {
            PlanoContaResponse categoria = exigirCategoriaAnalitica(pedido.planoContaId());

            conta.getRateios().stream()
                    .filter(r -> r.getPlanoContaId().equals(categoria.id()))
                    .findFirst()
                    .ifPresentOrElse(
                            existente -> existente.setValor(pedido.valor()),
                            () -> {
                                RateioContaReceber r = new RateioContaReceber();
                                r.setContaReceber(conta);
                                r.setPlanoContaId(categoria.id());
                                r.setCategoria(categoria.rotulo());
                                r.setValor(pedido.valor());
                                conta.getRateios().add(r);
                            });
        }
    }

    /** RN01: conta consolidada agrupa outras e nao aceita lancamento. */
    private PlanoContaResponse exigirCategoriaAnalitica(Long planoContaId) {
        // Chamada REST ao plano-conta-service (Feign + Retry + Circuit Breaker).
        // Categoria inexistente -> 404; servico fora do ar -> 503.
        PlanoContaResponse categoria = planoContaIntegracao.buscar(planoContaId);

        if (!categoria.aceitaLancamento()) {
            throw new NegocioException(
                    "A categoria '%s' e consolidada e nao aceita lancamento.".formatted(categoria.descricao()));
        }
        return categoria;
    }

    // ------------------------------------------------------------------
    // Quitacao
    // ------------------------------------------------------------------

    /** Previa do valor devido numa data, sem gravar nada. */
    public SimulacaoRecebimentoResponse simular(Long id, LocalDate data) {
        ContaReceber conta = carregar(id);
        LocalDate dataSimulada = data != null ? data : LocalDate.now();
        Encargos encargos = calculadora.calcular(conta, dataSimulada);

        return new SimulacaoRecebimentoResponse(
                dataSimulada,
                conta.saldoDevedor(),
                encargos.desconto(),
                encargos.acrescimo(),
                encargos.aplicarSobre(conta.saldoDevedor()));
    }

    /**
     * RN07: quitar e registrar um recebimento, nunca apagar o titulo.
     * Aceita recebimento parcial - a situacao vira PARCIAL ate o saldo zerar.
     */
    @Transactional
    public ContaReceberResponse quitar(Long id, QuitacaoRecebimentoRequest req) {
        ContaReceber conta = carregar(id);

        if (Situacoes.CANCELADA.equals(conta.getSituacao().getCodigo())) {
            throw new NegocioException("Titulo cancelado nao pode ser quitado.");
        }
        if (conta.quitado()) {
            throw new NegocioException("Titulo " + conta.getNumeroTitulo() + " ja esta quitado.");
        }
        if (req.dataRecebimento().isBefore(conta.getEmissao())) {
            throw new NegocioException("O recebimento nao pode ser anterior a emissao do titulo.");
        }

        FormaPagamento forma = formaPagamentoRepository.findByCodigo(req.formaPagamento())
                .orElseThrow(() -> new NegocioException("Forma de recebimento invalida: " + req.formaPagamento()));

        // As Strategies decidem desconto e juros para esta data.
        Encargos encargos = calculadora.calcular(conta, req.dataRecebimento());
        BigDecimal valorDevido = encargos.aplicarSobre(conta.saldoDevedor());

        BigDecimal valorRecebido = req.valorRecebido() != null ? req.valorRecebido() : valorDevido;
        if (valorRecebido.compareTo(valorDevido) > 0) {
            throw new NegocioException(
                    "O valor pago (%s) excede o devido nesta data (%s).".formatted(valorRecebido, valorDevido));
        }

        Recebimento recebimento = new Recebimento();
        recebimento.setContaReceber(conta);
        recebimento.setFormaPagamento(forma);
        recebimento.setDataRecebimento(req.dataRecebimento());
        recebimento.setValorRecebido(valorRecebido);
        recebimento.setDescontoAplicado(encargos.desconto());
        recebimento.setAcrescimoAplicado(encargos.acrescimo());
        recebimento.setObservacao(req.observacao());
        conta.getRecebimentos().add(recebimento);

        boolean integral = valorRecebido.compareTo(valorDevido) == 0;
        conta.setSituacao(situacao(integral ? Situacoes.RECEBIDA : Situacoes.PARCIAL));

        return mapper.paraResposta(contaRepository.save(conta));
    }

    // ------------------------------------------------------------------
    // Alteracao e cancelamento
    // ------------------------------------------------------------------

    @Transactional
    public ContaReceberResponse alterar(Long id, ContaReceberRequest req) {
        ContaReceber conta = carregar(id);

        if (!conta.getRecebimentos().isEmpty()) {
            throw new NegocioException("Titulo com recebimento registrado nao pode ser alterado.");
        }

        // Mesma regra do lancamento. Sem esta conferencia, a data invalida so
        // era barrada pelo CHECK do banco, e o usuario recebia o erro generico
        // de restricao (409) em vez da mensagem da regra (422).
        if (req.vencimento().isBefore(req.emissao())) {
            throw new NegocioException("O vencimento nao pode ser anterior a emissao.");
        }

        // Numero do titulo: so valida a unicidade se de fato mudou.
        if (!conta.getNumeroTitulo().equals(req.numeroTitulo())) {
            if (contaRepository.existsByNumeroTitulo(req.numeroTitulo())) {
                throw new NegocioException(
                        "Ja existe um titulo com o numero " + req.numeroTitulo() + ".");
            }
            conta.setNumeroTitulo(req.numeroTitulo());
        }

        // Trocar a pessoa exige o mesmo papel que o lancamento exige.
        if (!conta.getPessoaId().equals(req.pessoaId())) {
            definirPessoa(conta, exigirPessoaComCliente(req.pessoaId()));
        }

        conta.setTipoTitulo(exigirTipoTitulo(req.tipoTitulo()));
        conta.setValor(req.valor());
        conta.setEmissao(req.emissao());
        conta.setVencimento(req.vencimento());
        conta.setDesconto(ContaReceberMapper.ouZero(req.desconto()));
        conta.setValidadeDesconto(req.validadeDesconto());
        conta.setAcrescimoDia(ContaReceberMapper.ouZero(req.acrescimoDia()));
        conta.setObservacao(req.observacao());

        reconciliarRateios(conta, req.rateios());

        return mapper.paraResposta(contaRepository.save(conta));
    }

    /** RN07: cancelar muda a situacao; o registro continua na base. */
    @Transactional
    public ContaReceberResponse cancelar(Long id) {
        ContaReceber conta = carregar(id);

        if (!conta.getRecebimentos().isEmpty()) {
            throw new NegocioException("Titulo com recebimento registrado nao pode ser cancelado.");
        }

        conta.setSituacao(situacao(Situacoes.CANCELADA));
        return mapper.paraResposta(contaRepository.save(conta));
    }

    /**
     * Marca como VENCIDA todo titulo em aberto cujo vencimento ja passou.
     * O livro derivava isso na tela; aqui a situacao e dado explicito.
     */
    @Transactional
    public int atualizarVencidas() {
        List<ContaReceber> vencidas =
                contaRepository.findBySituacaoCodigoAndVencimentoBefore(Situacoes.ABERTA, LocalDate.now());
        SituacaoConta situacaoVencida = situacao(Situacoes.VENCIDA);
        vencidas.forEach(c -> c.setSituacao(situacaoVencida));
        contaRepository.saveAll(vencidas);
        return vencidas.size();
    }

    /**
     * RN04 (livro, cap. 3, p. 56): titulo so pode ser vinculado a quem esta
     * cadastrado com o papel correspondente. Vale tanto no lancamento
     * quanto na troca de pessoa durante a alteracao.
     */
    private PessoaResponse exigirPessoaComCliente(Long pessoaId) {
        // Chamada REST ao pessoa-service (Feign + Retry + Circuit Breaker).
        // Pessoa inexistente -> 404; servico fora do ar -> 503.
        PessoaResponse pessoa = pessoaIntegracao.buscar(pessoaId);

        if (!pessoa.temPapel(PAPEL_CLIENTE)) {
            throw new NegocioException(
                    "A pessoa '%s' nao esta cadastrada como cliente.".formatted(pessoa.nome()));
        }
        // Pessoa inativada (exclusao logica) continua no historico, mas nao
        // recebe titulos novos.
        if (Boolean.FALSE.equals(pessoa.ativo())) {
            throw new NegocioException(
                    "A pessoa '%s' esta inativa e nao pode receber novos titulos.".formatted(pessoa.nome()));
        }
        return pessoa;
    }

    /** Guarda no titulo o id e a copia do nome e documento da pessoa. */
    private void definirPessoa(ContaReceber conta, PessoaResponse pessoa) {
        conta.setPessoaId(pessoa.id());
        conta.setPessoaNome(pessoa.nome());
        conta.setPessoaDocumento(pessoa.documento());
    }

    private TipoTitulo exigirTipoTitulo(String codigo) {
        return tipoTituloRepository.findByCodigo(codigo)
                .orElseThrow(() -> new NegocioException("Tipo de titulo invalido: " + codigo));
    }

    private SituacaoConta situacao(String codigo) {
        return situacaoRepository.findByCodigo(codigo)
                .orElseThrow(() -> new IllegalStateException(
                        "Situacao '" + codigo + "' ausente. Verifique a migration V2."));
    }
}
