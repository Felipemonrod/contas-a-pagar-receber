import { requisitar } from './http';
import type {
  ContaReceberApi,
  ContaReceberNova,
  QuitacaoRecebimentoNova,
  SimulacaoApi,
  Situacao,
} from './tipos';

export type FiltroContaReceber = {
  situacao?: Situacao;
  de?: string;
  ate?: string;
};

export function listarContasReceber(
  filtro: FiltroContaReceber = {},
): Promise<ContaReceberApi[]> {
  const parametros = new URLSearchParams();
  if (filtro.situacao) parametros.set('situacao', filtro.situacao);
  if (filtro.de) parametros.set('de', filtro.de);
  if (filtro.ate) parametros.set('ate', filtro.ate);

  const consulta = parametros.toString();
  return requisitar<ContaReceberApi[]>(`/contas-receber${consulta ? `?${consulta}` : ''}`);
}

export function criarContaReceber(conta: ContaReceberNova): Promise<ContaReceberApi> {
  return requisitar<ContaReceberApi>('/contas-receber', { metodo: 'POST', corpo: conta });
}

export function atualizarContaReceber(
  id: number,
  conta: ContaReceberNova,
): Promise<ContaReceberApi> {
  return requisitar<ContaReceberApi>(`/contas-receber/${id}`, { metodo: 'PUT', corpo: conta });
}

export function receberContaReceber(
  id: number,
  quitacao: QuitacaoRecebimentoNova,
): Promise<ContaReceberApi> {
  return requisitar<ContaReceberApi>(`/contas-receber/${id}/recebimento`, {
    metodo: 'POST',
    corpo: quitacao,
  });
}

export function simularRecebimento(id: number, data: string): Promise<SimulacaoApi> {
  return requisitar<SimulacaoApi>(`/contas-receber/${id}/simulacao?data=${data}`);
}

export function listarReceberInadimplentes(): Promise<ContaReceberApi[]> {
  return requisitar<ContaReceberApi[]>('/contas-receber/inadimplentes');
}

export function cancelarContaReceber(id: number): Promise<ContaReceberApi> {
  return requisitar<ContaReceberApi>(`/contas-receber/${id}`, { metodo: 'DELETE' });
}
