package com.ifgoianomih.conta_pagar_service.contapagar;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ifgoianomih.conta_pagar_service.contapagar.dto.ContaPagarRequest;
import com.ifgoianomih.conta_pagar_service.contapagar.dto.ContaPagarResponse;
import com.ifgoianomih.conta_pagar_service.contapagar.dto.QuitacaoRequest;
import com.ifgoianomih.conta_pagar_service.contapagar.dto.RateioRequest;
import com.ifgoianomih.conta_pagar_service.contapagar.dto.SimulacaoQuitacaoResponse;
import com.ifgoianomih.conta_pagar_service.dominio.FormaPagamento;
import com.ifgoianomih.conta_pagar_service.dominio.FormaPagamentoRepository;
import com.ifgoianomih.conta_pagar_service.dominio.SituacaoConta;
import com.ifgoianomih.conta_pagar_service.dominio.SituacaoContaRepository;
import com.ifgoianomih.conta_pagar_service.dominio.Situacoes;
import com.ifgoianomih.conta_pagar_service.dominio.TipoTitulo;
import com.ifgoianomih.conta_pagar_service.dominio.TipoTituloRepository;
import com.ifgoianomih.conta_pagar_service.integracao.PessoaIntegracao;
import com.ifgoianomih.conta_pagar_service.integracao.PlanoContaIntegracao;
import com.ifgoianomih.conta_pagar_service.response.PessoaResponse;
import com.ifgoianomih.conta_pagar_service.response.PlanoContaResponse;
import com.ifgoianomih.conta_pagar_service.shared.encargo.CalculadoraEncargos;
import com.ifgoianomih.conta_pagar_service.shared.encargo.Encargos;
import com.ifgoianomih.conta_pagar_service.shared.exception.NegocioException;
import com.ifgoianomih.conta_pagar_service.shared.exception.RecursoNaoEncontradoException;

@Service
@Transactional(readOnly = true)
public class ContaPagarService {

    private static final String PAPEL_FORNECEDOR = "FORNECEDOR";

    private final ContaPagarRepository contaRepository;
    private final PessoaIntegracao pessoaIntegracao;
    private final PlanoContaIntegracao planoContaIntegracao;
    private final TipoTituloRepository tipoTituloRepository;
    private final SituacaoContaRepository situacaoRepository;
    private final FormaPagamentoRepository formaPagamentoRepository;
    private final CalculadoraEncargos calculadora;
    private final ContaPagarMapper mapper;

    public ContaPagarService(ContaPagarRepository contaRepository,
            PessoaIntegracao pessoaIntegracao,
            PlanoContaIntegracao planoContaIntegracao,
            TipoTituloRepository tipoTituloRepository,
            SituacaoContaRepository situacaoRepository,
            FormaPagamentoRepository formaPagamentoRepository,
            CalculadoraEncargos calculadora,
            ContaPagarMapper mapper) {
        this.contaRepository = contaRepository;
        this.pessoaIntegracao = pessoaIntegracao;
        this.planoContaIntegracao = planoContaIntegracao;
        this.tipoTituloRepository = tipoTituloRepository;
        this.situacaoRepository = situacaoRepository;
        this.formaPagamentoRepository = formaPagamentoRepository;
        this.calculadora = calculadora;
        this.mapper = mapper;
    }

public List<ContaPagarResponse> listar(String situacao, LocalDate de, LocalDate ate) {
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

    public ContaPagarResponse buscar(Long id) {
        return mapper.paraResposta(carregar(id));
    }

    private ContaPagar carregar(Long id) {
        return contaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Conta a pagar", id));
    }

    public List<ContaPagarResponse> inadimplentes() {
        return mapper.paraResposta(
                contaRepository.findBySituacaoCodigoAndVencimentoBefore(Situacoes.ABERTA, LocalDate.now()));
    }

@Transactional
    public ContaPagarResponse lancar(ContaPagarRequest req) {
        return mapper.paraResposta(lancarTitulo(req));
    }

    @Transactional
    public ContaPagar lancarTitulo(ContaPagarRequest req) {
        if (contaRepository.existsByNumeroTitulo(req.numeroTitulo())) {
            throw new NegocioException("Ja existe um titulo com o numero " + req.numeroTitulo() + ".");
        }
        if (req.vencimento().isBefore(req.emissao())) {
            throw new NegocioException("O vencimento nao pode ser anterior a emissao.");
        }

        PessoaResponse fornecedor = exigirPessoaComFornecedor(req.pessoaId());
        TipoTitulo tipo = exigirTipoTitulo(req.tipoTitulo());

        ContaPagar conta = new ContaPagar();
        conta.setNumeroTitulo(req.numeroTitulo());
        definirPessoa(conta, fornecedor);
        conta.setTipoTitulo(tipo);
        conta.setSituacao(situacao(Situacoes.ABERTA));
        conta.setValor(req.valor());
        conta.setEmissao(req.emissao());
        conta.setVencimento(req.vencimento());
        conta.setDesconto(ContaPagarMapper.ouZero(req.desconto()));
        conta.setValidadeDesconto(req.validadeDesconto());
        conta.setAcrescimoDia(ContaPagarMapper.ouZero(req.acrescimoDia()));
        conta.setObservacao(req.observacao());

        aplicarRateios(conta, req.rateios());

        return contaRepository.save(conta);
    }

    private void aplicarRateios(ContaPagar conta, List<RateioRequest> pedidos) {
        if (pedidos == null || pedidos.isEmpty()) {
            return;
        }

        BigDecimal somaRateio = BigDecimal.ZERO;

        for (RateioRequest pedido : pedidos) {
            PlanoContaResponse categoria = exigirCategoriaAnalitica(pedido.planoContaId());

            RateioContaPagar rateio = new RateioContaPagar();
            rateio.setContaPagar(conta);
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

    private void reconciliarRateios(ContaPagar conta, List<RateioRequest> pedidos) {
        List<RateioRequest> novos = pedidos != null ? pedidos : List.of();

        BigDecimal soma = novos.stream()
                .map(RateioRequest::valor)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (!novos.isEmpty() && soma.compareTo(conta.getValor()) != 0) {
            throw new NegocioException(
                    "A soma do rateio (%s) difere do valor do titulo (%s).".formatted(soma, conta.getValor()));
        }

        Set<Long> categoriasPedidas = novos.stream()
                .map(RateioRequest::planoContaId)
                .collect(Collectors.toSet());

        conta.getRateios().removeIf(r -> !categoriasPedidas.contains(r.getPlanoContaId()));

        for (RateioRequest pedido : novos) {
            PlanoContaResponse categoria = exigirCategoriaAnalitica(pedido.planoContaId());

            conta.getRateios().stream()
                    .filter(r -> r.getPlanoContaId().equals(categoria.id()))
                    .findFirst()
                    .ifPresentOrElse(
                            existente -> existente.setValor(pedido.valor()),
                            () -> {
                                RateioContaPagar r = new RateioContaPagar();
                                r.setContaPagar(conta);
                                r.setPlanoContaId(categoria.id());
                                r.setCategoria(categoria.rotulo());
                                r.setValor(pedido.valor());
                                conta.getRateios().add(r);
                            });
        }
    }

    private PlanoContaResponse exigirCategoriaAnalitica(Long planoContaId) {
        PlanoContaResponse categoria = planoContaIntegracao.buscar(planoContaId);

        if (!categoria.aceitaLancamento()) {
            throw new NegocioException(
                    "A categoria '%s' e consolidada e nao aceita lancamento.".formatted(categoria.descricao()));
        }
        return categoria;
    }

public SimulacaoQuitacaoResponse simular(Long id, LocalDate data) {
        ContaPagar conta = carregar(id);
        LocalDate dataSimulada = data != null ? data : LocalDate.now();
        Encargos encargos = calculadora.calcular(conta, dataSimulada);

        return new SimulacaoQuitacaoResponse(
                dataSimulada,
                conta.saldoDevedor(),
                encargos.desconto(),
                encargos.acrescimo(),
                encargos.aplicarSobre(conta.saldoDevedor()));
    }

    @Transactional
    public ContaPagarResponse quitar(Long id, QuitacaoRequest req) {
        ContaPagar conta = carregar(id);

        if (Situacoes.CANCELADA.equals(conta.getSituacao().getCodigo())) {
            throw new NegocioException("Titulo cancelado nao pode ser quitado.");
        }
        if (conta.quitado()) {
            throw new NegocioException("Titulo " + conta.getNumeroTitulo() + " ja esta quitado.");
        }
        if (req.dataPagamento().isBefore(conta.getEmissao())) {
            throw new NegocioException("O pagamento nao pode ser anterior a emissao do titulo.");
        }

        FormaPagamento forma = formaPagamentoRepository.findByCodigo(req.formaPagamento())
                .orElseThrow(() -> new NegocioException("Forma de pagamento invalida: " + req.formaPagamento()));

        Encargos encargos = calculadora.calcular(conta, req.dataPagamento());
        BigDecimal valorDevido = encargos.aplicarSobre(conta.saldoDevedor());

        BigDecimal valorPago = req.valorPago() != null ? req.valorPago() : valorDevido;
        if (valorPago.compareTo(valorDevido) > 0) {
            throw new NegocioException(
                    "O valor pago (%s) excede o devido nesta data (%s).".formatted(valorPago, valorDevido));
        }

        Pagamento pagamento = new Pagamento();
        pagamento.setContaPagar(conta);
        pagamento.setFormaPagamento(forma);
        pagamento.setDataPagamento(req.dataPagamento());
        pagamento.setValorPago(valorPago);
        pagamento.setDescontoAplicado(encargos.desconto());
        pagamento.setAcrescimoAplicado(encargos.acrescimo());
        pagamento.setObservacao(req.observacao());
        conta.getPagamentos().add(pagamento);

        boolean integral = valorPago.compareTo(valorDevido) == 0;
        conta.setSituacao(situacao(integral ? Situacoes.PAGA : Situacoes.PARCIAL));

        return mapper.paraResposta(contaRepository.save(conta));
    }

@Transactional
    public ContaPagarResponse alterar(Long id, ContaPagarRequest req) {
        ContaPagar conta = carregar(id);

        if (!conta.getPagamentos().isEmpty()) {
            throw new NegocioException("Titulo com pagamento registrado nao pode ser alterado.");
        }

        if (req.vencimento().isBefore(req.emissao())) {
            throw new NegocioException("O vencimento nao pode ser anterior a emissao.");
        }

        if (!conta.getNumeroTitulo().equals(req.numeroTitulo())) {
            if (contaRepository.existsByNumeroTitulo(req.numeroTitulo())) {
                throw new NegocioException(
                        "Ja existe um titulo com o numero " + req.numeroTitulo() + ".");
            }
            conta.setNumeroTitulo(req.numeroTitulo());
        }

        if (!conta.getPessoaId().equals(req.pessoaId())) {
            definirPessoa(conta, exigirPessoaComFornecedor(req.pessoaId()));
        }

        conta.setTipoTitulo(exigirTipoTitulo(req.tipoTitulo()));
        conta.setValor(req.valor());
        conta.setEmissao(req.emissao());
        conta.setVencimento(req.vencimento());
        conta.setDesconto(ContaPagarMapper.ouZero(req.desconto()));
        conta.setValidadeDesconto(req.validadeDesconto());
        conta.setAcrescimoDia(ContaPagarMapper.ouZero(req.acrescimoDia()));
        conta.setObservacao(req.observacao());

        reconciliarRateios(conta, req.rateios());

        return mapper.paraResposta(contaRepository.save(conta));
    }

    @Transactional
    public ContaPagarResponse cancelar(Long id) {
        ContaPagar conta = carregar(id);

        if (!conta.getPagamentos().isEmpty()) {
            throw new NegocioException("Titulo com pagamento registrado nao pode ser cancelado.");
        }

        conta.setSituacao(situacao(Situacoes.CANCELADA));
        return mapper.paraResposta(contaRepository.save(conta));
    }

    @Transactional
    public int atualizarVencidas() {
        List<ContaPagar> vencidas = contaRepository.findBySituacaoCodigoAndVencimentoBefore(Situacoes.ABERTA,
                LocalDate.now());
        SituacaoConta situacaoVencida = situacao(Situacoes.VENCIDA);
        vencidas.forEach(c -> c.setSituacao(situacaoVencida));
        contaRepository.saveAll(vencidas);
        return vencidas.size();
    }

    private PessoaResponse exigirPessoaComFornecedor(Long pessoaId) {
        PessoaResponse pessoa = pessoaIntegracao.buscar(pessoaId);

        if (!pessoa.temPapel(PAPEL_FORNECEDOR)) {
            throw new NegocioException(
                    "A pessoa '%s' nao esta cadastrada como fornecedor.".formatted(pessoa.nome()));
        }
        if (Boolean.FALSE.equals(pessoa.ativo())) {
            throw new NegocioException(
                    "A pessoa '%s' esta inativa e nao pode receber novos titulos.".formatted(pessoa.nome()));
        }
        return pessoa;
    }

    private void definirPessoa(ContaPagar conta, PessoaResponse pessoa) {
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
