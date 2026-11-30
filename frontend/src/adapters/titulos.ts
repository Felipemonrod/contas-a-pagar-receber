import type {
  ContaPagarApi,
  ContaPagarNova,
  RateioApi,
  ContaReceberApi,
  FormaPagamento,
  Papel,
  PessoaApi,
  Situacao,
  TipoTitulo,
} from '../api/tipos';
import type { RecordData } from '../data';

export type Direcao = 'PAGAR' | 'RECEBER';

export type Quitacao = {
  data: string;
  forma: FormaPagamento;
  valor: number;
};

export type Titulo = {
  id: number;
  numeroTitulo: string;
  pessoaId: number;
  pessoaNome: string;
  tipoTitulo: TipoTitulo;
  situacao: Situacao;
  valor: number;
  totalQuitado: number;
  saldoDevedor: number;
  emissao: string;
  vencimento: string;
  desconto: number | null;
  validadeDesconto: string | null;
  acrescimoDia: number | null;
  observacao: string | null;
  rateios: RateioApi[];
  quitacoes: Quitacao[];
};

export const TIPOS_DE_TITULO: Record<TipoTitulo, string> = {
  DUPLICATA: 'Duplicata',
  NOTA_PROMISSORIA: 'Nota Promissória',
  OUTROS: 'Outros',
};

export function tipoParaRotulo(tipo: TipoTitulo): string {
  return TIPOS_DE_TITULO[tipo];
}

export function rotuloParaTipo(rotulo: string): TipoTitulo {
  const encontrado = (Object.keys(TIPOS_DE_TITULO) as TipoTitulo[]).find(
    codigo => TIPOS_DE_TITULO[codigo] === rotulo,
  );
  return encontrado ?? 'OUTROS';
}

export type ConfiguracaoDoLado = {
  direcao: Direcao;
  papel: Papel;
  campoDaPessoa: string;
  situacaoQuitada: Situacao;
};

export const LADO_A_PAGAR: ConfiguracaoDoLado = {
  direcao: 'PAGAR',
  papel: 'FORNECEDOR',
  campoDaPessoa: 'Nome do Fornecedor',
  situacaoQuitada: 'PAGA',
};

export const LADO_A_RECEBER: ConfiguracaoDoLado = {
  direcao: 'RECEBER',
  papel: 'CLIENTE',
  campoDaPessoa: 'Nome do Cliente',
  situacaoQuitada: 'RECEBIDA',
};

export function dePagar(conta: ContaPagarApi): Titulo {
  const { totalPago, pagamentos, ...resto } = conta;
  return {
    ...resto,
    totalQuitado: totalPago,
    quitacoes: pagamentos.map(p => ({
      data: p.dataPagamento,
      forma: p.formaPagamento,
      valor: p.valorPago,
    })),
  };
}

export function deReceber(conta: ContaReceberApi): Titulo {
  const { totalRecebido, recebimentos, ...resto } = conta;
  return {
    ...resto,
    totalQuitado: totalRecebido,
    quitacoes: recebimentos.map(r => ({
      data: r.dataRecebimento,
      forma: r.formaPagamento,
      valor: r.valorRecebido,
    })),
  };
}

function dinheiroParaTexto(valor: number | null): string {
  return valor === null || valor === 0 ? '' : String(valor);
}

function textoParaDinheiro(texto: string): number | undefined {
  const limpo = texto.trim();
  if (!limpo) return undefined;
  const numero = Number(limpo);
  return Number.isFinite(numero) ? numero : undefined;
}

export function tituloParaRegistro(titulo: Titulo, lado: ConfiguracaoDoLado): RecordData {
  const ultima = titulo.quitacoes[titulo.quitacoes.length - 1];

  return {
    id: String(titulo.id),
    'Número do Título': titulo.numeroTitulo,
    [lado.campoDaPessoa]: titulo.pessoaNome,
    Tipo: tipoParaRotulo(titulo.tipoTitulo),
    'Valor do Título': String(titulo.valor),
    'Data de Emissão': titulo.emissao,
    'Data de Vencimento': titulo.vencimento,
    'Data de Pagamento': ultima?.data ?? '',
    Situação: titulo.situacao,
    'Valor do Desconto': dinheiroParaTexto(titulo.desconto),
    'Validade do Desconto': titulo.validadeDesconto ?? '',
    'Acréscimo por Dia': dinheiroParaTexto(titulo.acrescimoDia),
    Observação: titulo.observacao ?? '',
    'Total Pago': String(titulo.totalQuitado),
    'Saldo Devedor': String(titulo.saldoDevedor),
  };
}

export function registroParaTitulo(
  valores: Record<string, string>,
  pessoaId: number,
  tituloAtual?: Titulo,
): ContaPagarNova {
  const campo = (nome: string): string => (valores[nome] ?? '').trim();

  const rateios = tituloAtual?.rateios.length
    ? tituloAtual.rateios.map(r => ({ planoContaId: r.planoContaId, valor: r.valor }))
    : undefined;

  return {
    rateios,
    numeroTitulo: campo('Número do Título'),
    pessoaId,
    tipoTitulo: rotuloParaTipo(campo('Tipo')),
    valor: textoParaDinheiro(campo('Valor do Título')) ?? 0,
    emissao: campo('Data de Emissão'),
    vencimento: campo('Data de Vencimento'),
    desconto: textoParaDinheiro(campo('Valor do Desconto')),
    validadeDesconto: campo('Validade do Desconto') || undefined,
    acrescimoDia: textoParaDinheiro(campo('Acréscimo por Dia')),
    observacao: campo('Observação') || undefined,
  };
}

export function acharPessoaPorNome(
  nome: string,
  pessoas: PessoaApi[],
): PessoaApi | undefined {
  const procurado = nome.trim();
  return pessoas.find(pessoa => pessoa.nome === procurado);
}
