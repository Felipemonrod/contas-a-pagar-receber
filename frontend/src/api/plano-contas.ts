import { requisitar } from './http';
import type { PlanoContaApi, PlanoContaItemApi, PlanoContaNovo } from './tipos';

export function listarArvore(): Promise<PlanoContaApi[]> {
  return requisitar<PlanoContaApi[]>('/plano-contas');
}

export function listarAnaliticas(): Promise<PlanoContaItemApi[]> {
  return requisitar<PlanoContaItemApi[]>('/plano-contas/analiticas');
}

export function criarPlanoConta(conta: PlanoContaNovo): Promise<PlanoContaApi> {
  return requisitar<PlanoContaApi>('/plano-contas', { metodo: 'POST', corpo: conta });
}

export function atualizarPlanoConta(
  id: number,
  conta: PlanoContaNovo,
): Promise<PlanoContaApi> {
  return requisitar<PlanoContaApi>(`/plano-contas/${id}`, { metodo: 'PUT', corpo: conta });
}

export function excluirPlanoConta(id: number): Promise<void> {
  return requisitar<void>(`/plano-contas/${id}`, { metodo: 'DELETE' });
}
