import { requisitar } from './http';
import type { InadimplenciaApi, ResumoApi, TotalPorCategoriaApi } from './tipos';

function periodo(de?: string, ate?: string): string {
  const parametros = new URLSearchParams();
  if (de) parametros.set('de', de);
  if (ate) parametros.set('ate', ate);
  const consulta = parametros.toString();
  return consulta ? `?${consulta}` : '';
}

export function obterResumo(de?: string, ate?: string): Promise<ResumoApi> {
  return requisitar<ResumoApi>(`/relatorios/resumo${periodo(de, ate)}`);
}

export function obterPorCategoria(de?: string, ate?: string): Promise<TotalPorCategoriaApi[]> {
  return requisitar<TotalPorCategoriaApi[]>(`/relatorios/por-categoria${periodo(de, ate)}`);
}

export function obterInadimplencia(de?: string, ate?: string): Promise<InadimplenciaApi> {
  return requisitar<InadimplenciaApi>(`/relatorios/inadimplencia${periodo(de, ate)}`);
}
