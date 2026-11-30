import { requisitar } from './http';
import type { ChequeApi, ChequeNovo, MudancaDeSituacao, SituacaoCheque } from './tipos';

export type FiltroCheque = {
  situacao?: SituacaoCheque;
  pessoaId?: number;
  de?: string;
  ate?: string;
};

export function listarCheques(filtro: FiltroCheque = {}): Promise<ChequeApi[]> {
  const parametros = new URLSearchParams();
  if (filtro.situacao) parametros.set('situacao', filtro.situacao);
  if (filtro.pessoaId) parametros.set('pessoaId', String(filtro.pessoaId));
  if (filtro.de) parametros.set('de', filtro.de);
  if (filtro.ate) parametros.set('ate', filtro.ate);

  const consulta = parametros.toString();
  return requisitar<ChequeApi[]>(`/cheques${consulta ? `?${consulta}` : ''}`);
}

export function listarChequesADepositar(): Promise<ChequeApi[]> {
  return requisitar<ChequeApi[]>('/cheques/a-depositar');
}

export function criarCheque(cheque: ChequeNovo): Promise<ChequeApi> {
  return requisitar<ChequeApi>('/cheques', { metodo: 'POST', corpo: cheque });
}

export function atualizarCheque(id: number, cheque: ChequeNovo): Promise<ChequeApi> {
  return requisitar<ChequeApi>(`/cheques/${id}`, { metodo: 'PUT', corpo: cheque });
}

export function mudarSituacaoDoCheque(
  id: number,
  mudanca: MudancaDeSituacao,
): Promise<ChequeApi> {
  return requisitar<ChequeApi>(`/cheques/${id}/situacao`, { metodo: 'POST', corpo: mudanca });
}

export function excluirCheque(id: number): Promise<void> {
  return requisitar<void>(`/cheques/${id}`, { metodo: 'DELETE' });
}
