import { requisitar } from './http';
import type { DespesaApi, DespesaNova, GerarTituloNovo } from './tipos';
import type { ContaPagarApi } from './tipos';

export function listarDespesas(apenasPrevistas = false): Promise<DespesaApi[]> {
  return requisitar<DespesaApi[]>(`/despesas${apenasPrevistas ? '?previstas=true' : ''}`);
}

export function criarDespesa(despesa: DespesaNova): Promise<DespesaApi> {
  return requisitar<DespesaApi>('/despesas', { metodo: 'POST', corpo: despesa });
}

export function atualizarDespesa(id: number, despesa: DespesaNova): Promise<DespesaApi> {
  return requisitar<DespesaApi>(`/despesas/${id}`, { metodo: 'PUT', corpo: despesa });
}

export function excluirDespesa(id: number): Promise<void> {
  return requisitar<void>(`/despesas/${id}`, { metodo: 'DELETE' });
}

export function gerarTitulo(id: number, dados: GerarTituloNovo): Promise<ContaPagarApi> {
  return requisitar<ContaPagarApi>(`/despesas/${id}/gerar-titulo`, {
    metodo: 'POST',
    corpo: dados,
  });
}
