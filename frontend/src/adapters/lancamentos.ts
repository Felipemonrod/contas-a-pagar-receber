import type { LancamentoApi, LancamentoNovo, PlanoContaItemApi } from '../api/tipos';
import type { RecordData } from '../data';

export const STATUS_DO_LANCAMENTO = {
  ATIVO: 'Ativo',
  ESTORNADO: 'Estornado',
} as const;

export function rotuloDaConta(conta: PlanoContaItemApi): string {
  return `${conta.codigo} - ${conta.descricao}`;
}

export function acharContaPorRotulo(
  rotulo: string,
  contas: PlanoContaItemApi[],
): PlanoContaItemApi | undefined {
  const procurado = rotulo.trim();
  return contas.find(conta => rotuloDaConta(conta) === procurado);
}

export function lancamentoParaRegistro(lancamento: LancamentoApi): RecordData {
  return {
    id: String(lancamento.id),
    Registro: String(lancamento.id),
    Data: lancamento.data,
    'Conta de Crédito': lancamento.contaCredito,
    'Conta de Débito': lancamento.contaDebito,
    Valor: String(lancamento.valor),
    Descrição: lancamento.descricao,
    Situação: STATUS_DO_LANCAMENTO[lancamento.status],
  };
}

export function registroParaLancamento(
  valores: Record<string, string>,
  contaCreditoId: number,
  contaDebitoId: number,
): LancamentoNovo {
  const campo = (nome: string): string => (valores[nome] ?? '').trim();

  return {
    contaCreditoId,
    contaDebitoId,
    valor: Number(campo('Valor')) || 0,
    descricao: campo('Descrição'),
    data: campo('Data'),
  };
}
