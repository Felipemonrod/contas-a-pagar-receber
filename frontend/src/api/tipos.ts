export type Papel = 'CLIENTE' | 'FORNECEDOR';

export type TipoTelefone = string;

export type TelefoneApi = {
  id: number;
  numero: string;
  ramal: string | null;
  tipo: TipoTelefone;
};

export type EnderecoApi = {
  id: number;
  logradouro: string;
  numero: string | null;
  complemento: string | null;
  bairro: string | null;
  cep: string | null;
  cidade: string;
  uf: string;
  principal: boolean;
};

export type PessoaApi = {
  id: number;
  nome: string;
  documento: string;
  inscricaoEstadual: string | null;
  email: string | null;
  contato: string | null;
  condicaoPagamento: string | null;
  descontoNegociado: string | null;
  prazoEntregaDias: number | null;
  vendedor: string | null;
  ativo: boolean;
  papeis: Papel[];
  telefones: TelefoneApi[];
  enderecos: EnderecoApi[];
};

export type TelefoneNovo = {
  numero: string;
  ramal?: string;
  tipo?: TipoTelefone;
};

export type EnderecoNovo = {
  logradouro: string;
  numero?: string;
  complemento?: string;
  bairro?: string;
  cep?: string;
  cidade: string;
  uf: string;
  principal?: boolean;
};

export type PessoaNova = {
  nome: string;
  documento: string;
  papeis: Papel[];
  inscricaoEstadual?: string;
  email?: string;
  contato?: string;
  condicaoPagamento?: string;
  descontoNegociado?: string;
  prazoEntregaDias?: number;
  vendedor?: string;
  telefones: TelefoneNovo[];
  enderecos: EnderecoNovo[];
};

export type TipoTitulo = 'DUPLICATA' | 'NOTA_PROMISSORIA' | 'OUTROS';

export type FormaPagamento =
  | 'DINHEIRO'
  | 'PIX'
  | 'BOLETO'
  | 'TRANSFERENCIA'
  | 'CHEQUE'
  | 'CARTAO';

export type Situacao = 'ABERTA' | 'PARCIAL' | 'PAGA' | 'RECEBIDA' | 'VENCIDA' | 'CANCELADA';

export type RateioApi = {
  planoContaId: number;
  categoria: string;
  valor: number;
};

export type PagamentoApi = {
  id: number;
  dataPagamento: string;
  formaPagamento: FormaPagamento;
  valorPago: number;
  descontoAplicado: number;
  acrescimoAplicado: number;
};

export type ContaPagarApi = {
  id: number;
  numeroTitulo: string;
  pessoaId: number;
  pessoaNome: string;
  tipoTitulo: TipoTitulo;
  situacao: Situacao;
  valor: number;
  totalPago: number;
  saldoDevedor: number;
  emissao: string;
  vencimento: string;
  desconto: number | null;
  validadeDesconto: string | null;
  acrescimoDia: number | null;
  observacao: string | null;
  rateios: RateioApi[];
  pagamentos: PagamentoApi[];
};

export type ContaPagarNova = {
  numeroTitulo: string;
  pessoaId: number;
  tipoTitulo: TipoTitulo;
  valor: number;
  emissao: string;
  vencimento: string;
  desconto?: number;
  validadeDesconto?: string;
  acrescimoDia?: number;
  observacao?: string;
  rateios?: RateioNovo[];
};

export type RateioNovo = {
  planoContaId: number;
  valor: number;
};

export type QuitacaoNova = {
  dataPagamento: string;
  formaPagamento: FormaPagamento;
  valorPago?: number;
  observacao?: string;
};

export type SimulacaoApi = {
  dataSimulada: string;
  valorOriginal: number;
  descontoAplicado: number;
  acrescimoAplicado: number;
  valorDevido: number;
};

export type RecebimentoApi = {
  id: number;
  dataRecebimento: string;
  formaPagamento: FormaPagamento;
  valorRecebido: number;
  descontoAplicado: number;
  acrescimoAplicado: number;
};

export type ContaReceberApi = {
  id: number;
  numeroTitulo: string;
  pessoaId: number;
  pessoaNome: string;
  tipoTitulo: TipoTitulo;
  situacao: Situacao;
  valor: number;
  totalRecebido: number;
  saldoDevedor: number;
  emissao: string;
  vencimento: string;
  desconto: number | null;
  validadeDesconto: string | null;
  acrescimoDia: number | null;
  observacao: string | null;
  rateios: RateioApi[];
  recebimentos: RecebimentoApi[];
};

export type ContaReceberNova = ContaPagarNova;

export type QuitacaoRecebimentoNova = {
  dataRecebimento: string;
  formaPagamento: FormaPagamento;
  valorRecebido?: number;
  observacao?: string;
};

export type PlanoContaApi = {
  id: number;
  codigo: string;
  descricao: string;
  consolidada: boolean;
  codigoSuperior: string | null;
  subcontas: PlanoContaApi[];
};

export type PlanoContaItemApi = {
  id: number;
  codigo: string;
  descricao: string;
  consolidada: boolean;
};

export type PlanoContaNovo = {
  codigo: string;
  descricao: string;
  codigoSuperior?: string;
  consolidada: boolean;
};

export type DespesaApi = {
  id: number;
  planoContaId: number;
  categoria: string;
  descricao: string;
  valorPrevisto: number;
  dataLancamento: string;
  previsaoPagamento: string;
  realizada: boolean;
  contaPagarId: number | null;
  numeroTitulo: string | null;
};

export type DespesaNova = {
  planoContaId: number;
  descricao: string;
  valorPrevisto: number;
  previsaoPagamento: string;
};

export type GerarTituloNovo = {
  numeroTitulo: string;
  pessoaId: number;
  valor: number;
  emissao: string;
  vencimento: string;
  tipoTitulo?: TipoTitulo;
};

export type PosicaoApi = {
  quantidadeTitulos: number;
  valorTotal: number;
  valorQuitado: number;
  saldoEmAberto: number;
  quantidadeVencidos: number;
  valorVencido: number;
};

export type ResumoApi = {
  de: string;
  ate: string;
  contasAPagar: PosicaoApi;
  contasAReceber: PosicaoApi;
  saldoProjetado: number;
  saldoRealizado: number;
};

export type TotalPorCategoriaApi = {
  codigo: string;
  descricao: string;
  totalAPagar: number;
  totalAReceber: number;
};

export type TituloVencidoApi = {
  origem: 'CONTA_A_PAGAR' | 'CONTA_A_RECEBER';
  numeroTitulo: string;
  pessoa: string;
  vencimento: string;
  diasAtraso: number;
  saldoDevedor: number;
};

export type InadimplenciaApi = {
  posicaoEm: string;
  totalAPagarVencido: number;
  totalAReceberVencido: number;
  titulos: TituloVencidoApi[];
};

export type ContaCorrenteApi = {
  id: number;
  agenciaId: number;
  numero: string;
  tipo: string;
  limite: number | null;
  ativa: boolean;
  identificacao: string;
};

export type AgenciaApi = {
  id: number;
  bancoId: number;
  bancoCodigo: string;
  bancoNome: string;
  numero: string;
  nome: string | null;
  endereco: string | null;
  gerente: string | null;
  telefone: string | null;
  ramal: string | null;
  fax: string | null;
  email: string | null;
  contas: ContaCorrenteApi[];
};

export type BancoApi = {
  id: number;
  codigo: string;
  nome: string;
  agencias: AgenciaApi[];
};

export type BancoItemApi = {
  id: number;
  codigo: string;
  nome: string;
};

export type BancoNovo = {
  codigo: string;
  nome: string;
};

export type AgenciaNova = {
  bancoId: number;
  numero: string;
  nome?: string;
  gerente?: string;
  telefone?: string;
  ramal?: string;
  fax?: string;
  email?: string;
  endereco?: string;
};

export type ContaCorrenteNova = {
  agenciaId: number;
  numero: string;
  tipo?: string;
  limite?: number;
};

export type CartorioApi = {
  id: number;
  nome: string;
  contato: string | null;
  telefone: string | null;
};

export type CartorioNovo = {
  nome: string;
  contato?: string;
  telefone?: string;
};

export type SituacaoRemessa = 'ENVIADA' | 'PROTESTADA' | 'BAIXADA';

export type RemessaApi = {
  id: number;
  cartorioId: number;
  cartorioNome: string;
  contaReceberId: number;
  numeroTitulo: string;
  cliente: string;
  valorTitulo: number;
  saldoDevedor: number;
  vencimentoTitulo: string;
  dataRemessa: string;
  dataProtesto: string | null;
  dataBaixa: string | null;
  situacao: SituacaoRemessa;
  observacao: string | null;
};

export type RemessaNova = {
  cartorioId: number;
  contaReceberId: number;
  dataRemessa?: string;
  observacao?: string;
};

export type StatusLancamento = 'ATIVO' | 'ESTORNADO';

export type LancamentoApi = {
  id: number;
  contaCreditoId: number;
  contaCredito: string;
  contaDebitoId: number;
  contaDebito: string;
  valor: number;
  descricao: string;
  data: string;
  status: StatusLancamento;
};

export type LancamentoNovo = {
  contaCreditoId: number;
  contaDebitoId: number;
  valor: number;
  descricao: string;
  data: string;
};

export type SituacaoCheque = 'EM_CARTEIRA' | 'DEPOSITADO' | 'COMPENSADO' | 'DEVOLVIDO';

export type ChequeApi = {
  id: number;
  numeroCheque: string;
  pessoaId: number;
  emitente: string;
  contaCorrenteId: number;
  contaCorrente: string;
  emissao: string;
  deposito: string;
  valor: number;
  situacao: SituacaoCheque;
  vencido: boolean;
  contaReceberId: number | null;
  numeroTitulo: string | null;
  descricao: string | null;
};

export type ChequeNovo = {
  numeroCheque: string;
  pessoaId: number;
  contaCorrenteId: number;
  emissao: string;
  deposito: string;
  valor: number;
  contaReceberId?: number;
  descricao?: string;
};

export type MudancaDeSituacao = {
  situacao: SituacaoCheque;
  observacao?: string;
};
