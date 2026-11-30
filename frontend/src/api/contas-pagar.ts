import { requisitar } from './http';
import type {
  ContaPagarApi,
  ContaPagarNova,
  QuitacaoNova,
  SimulacaoApi,
  Situacao,
} from './tipos';

export type FiltroContaPagar = {
  situacao?: Situacao;
  de?: string;
  ate?: string;
};

export function listarContasPagar(filtro: FiltroContaPagar = {}): Promise<ContaPagarApi[]> {
  const parametros = new URLSearchParams();
  if (filtro.situacao) parametros.set('situacao', filtro.situacao);
  if (filtro.de) parametros.set('de', filtro.de);
  if (filtro.ate) parametros.set('ate', filtro.ate);

  const consulta = parametros.toString();
  return requisitar<ContaPagarApi[]>(`/contas-pagar${consulta ? `?${consulta}` : ''}`);
}

export function criarContaPagar(conta: ContaPagarNova): Promise<ContaPagarApi> {
  return requisitar<ContaPagarApi>('/contas-pagar', { metodo: 'POST', corpo: conta });
}

export function atualizarContaPagar(id: number, conta: ContaPagarNova): Promise<ContaPagarApi> {
  return requisitar<ContaPagarApi>(`/contas-pagar/${id}`, { metodo: 'PUT', corpo: conta });
}

export function quitarContaPagar(id: number, quitacao: QuitacaoNova): Promise<ContaPagarApi> {
  return requisitar<ContaPagarApi>(`/contas-pagar/${id}/pagamento`, {
    metodo: 'POST',
    corpo: quitacao,
  });
}

export function simularQuitacao(id: number, data: string): Promise<SimulacaoApi> {
  return requisitar<SimulacaoApi>(`/contas-pagar/${id}/simulacao?data=${data}`);
}

export function cancelarContaPagar(id: number): Promise<ContaPagarApi> {
  return requisitar<ContaPagarApi>(`/contas-pagar/${id}`, { metodo: 'DELETE' });
}
