import { requisitar } from './http';
import type { Papel, PessoaApi, PessoaNova } from './tipos';

export function listarPessoas(papel: Papel, nome?: string): Promise<PessoaApi[]> {
  const parametros = new URLSearchParams({ papel });
  if (nome && nome.trim()) parametros.set('nome', nome.trim());

  return requisitar<PessoaApi[]>(`/pessoas?${parametros.toString()}`);
}

export function criarPessoa(pessoa: PessoaNova): Promise<PessoaApi> {
  return requisitar<PessoaApi>('/pessoas', { metodo: 'POST', corpo: pessoa });
}

export function atualizarPessoa(id: number, pessoa: PessoaNova): Promise<PessoaApi> {
  return requisitar<PessoaApi>(`/pessoas/${id}`, { metodo: 'PUT', corpo: pessoa });
}

export function inativarPessoa(id: number): Promise<PessoaApi> {
  return requisitar<PessoaApi>(`/pessoas/${id}`, { metodo: 'DELETE' });
}
