import type { ChequeApi, ChequeNovo, ContaCorrenteApi, SituacaoCheque } from '../api/tipos';
import type { RecordData } from '../data';

export const SITUACOES_DO_CHEQUE: Record<SituacaoCheque, string> = {
  EM_CARTEIRA: 'Em carteira',
  DEPOSITADO: 'Depositado',
  COMPENSADO: 'Compensado',
  DEVOLVIDO: 'Devolvido',
};

export const PROXIMAS_SITUACOES: Record<SituacaoCheque, SituacaoCheque[]> = {
  EM_CARTEIRA: ['DEPOSITADO'],
  DEPOSITADO: ['COMPENSADO', 'DEVOLVIDO'],
  COMPENSADO: [],
  DEVOLVIDO: [],
};

export function chequeParaRegistro(cheque: ChequeApi): RecordData {
  return {
    id: String(cheque.id),
    Cliente: cheque.emitente,
    'Número do Cheque': cheque.numeroCheque,
    Emissão: cheque.emissao,
    'Data para Depósito': cheque.deposito,
    'Conta Corrente': cheque.contaCorrente,
    Valor: String(cheque.valor),
    Situação: SITUACOES_DO_CHEQUE[cheque.situacao],
    'Número do Título': cheque.numeroTitulo ?? '',
    Descrição: cheque.descricao ?? '',
  };
}

export function registroParaCheque(
  valores: Record<string, string>,
  pessoaId: number,
  contaCorrenteId: number,
): ChequeNovo {
  const campo = (nome: string): string => (valores[nome] ?? '').trim();

  return {
    numeroCheque: campo('Número do Cheque'),
    pessoaId,
    contaCorrenteId,
    emissao: campo('Emissão'),
    deposito: campo('Data para Depósito'),
    valor: Number(campo('Valor')) || 0,
    descricao: campo('Descrição') || undefined,
  };
}

export function acharContaCorrentePorIdentificacao(
  identificacao: string,
  contas: ContaCorrenteApi[],
): ContaCorrenteApi | undefined {
  const procurada = identificacao.trim();
  return contas.find(conta => conta.identificacao === procurada);
}
