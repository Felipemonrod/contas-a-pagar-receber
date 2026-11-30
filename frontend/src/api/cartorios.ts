import { requisitar } from './http';
import type { CartorioApi, CartorioNovo, RemessaApi, RemessaNova } from './tipos';

export function listarCartorios(): Promise<CartorioApi[]> {
  return requisitar<CartorioApi[]>('/cartorios');
}

export function criarCartorio(cartorio: CartorioNovo): Promise<CartorioApi> {
  return requisitar<CartorioApi>('/cartorios', { metodo: 'POST', corpo: cartorio });
}

export function atualizarCartorio(id: number, cartorio: CartorioNovo): Promise<CartorioApi> {
  return requisitar<CartorioApi>(`/cartorios/${id}`, { metodo: 'PUT', corpo: cartorio });
}

export function excluirCartorio(id: number): Promise<void> {
  return requisitar<void>(`/cartorios/${id}`, { metodo: 'DELETE' });
}

export function listarRemessas(apenasEmAberto = false): Promise<RemessaApi[]> {
  const consulta = apenasEmAberto ? '?emAberto=true' : '';
  return requisitar<RemessaApi[]>(`/remessas-cartorio${consulta}`);
}

export function criarRemessa(remessa: RemessaNova): Promise<RemessaApi> {
  return requisitar<RemessaApi>('/remessas-cartorio', { metodo: 'POST', corpo: remessa });
}

export function protestarRemessa(id: number, dataProtesto: string): Promise<RemessaApi> {
  return requisitar<RemessaApi>(`/remessas-cartorio/${id}/protesto`, {
    metodo: 'POST',
    corpo: { dataProtesto },
  });
}

export function baixarRemessa(
  id: number,
  dataBaixa: string,
  observacao?: string,
): Promise<RemessaApi> {
  return requisitar<RemessaApi>(`/remessas-cartorio/${id}/baixa`, {
    metodo: 'POST',
    corpo: { dataBaixa, observacao },
  });
}
