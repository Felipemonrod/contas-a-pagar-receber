import type { CartorioApi, ContaReceberApi, RemessaApi, SituacaoRemessa } from '../api/tipos';
import type { RecordData } from '../data';

export const SITUACOES_DA_REMESSA: Record<SituacaoRemessa, string> = {
  ENVIADA: 'Enviada',
  PROTESTADA: 'Protestada',
  BAIXADA: 'Baixada',
};

export function remessaParaRegistro(remessa: RemessaApi): RecordData {
  return {
    id: String(remessa.id),
    Nome: remessa.cliente,
    Cartório: remessa.cartorioNome,
    'Número do Título': remessa.numeroTitulo,
    Remessa: remessa.dataRemessa,
    Protesto: remessa.dataProtesto ?? '',
    Baixa: remessa.dataBaixa ?? '',
    Situação: SITUACOES_DA_REMESSA[remessa.situacao],
    'Saldo Devedor': String(remessa.saldoDevedor),
  };
}

export function rotuloDoTitulo(titulo: ContaReceberApi): string {
  return `${titulo.numeroTitulo} - ${titulo.pessoaNome}`;
}

export function acharTituloPorRotulo(
  rotulo: string,
  titulos: ContaReceberApi[],
): ContaReceberApi | undefined {
  const procurado = rotulo.trim();
  return titulos.find(titulo => rotuloDoTitulo(titulo) === procurado);
}

export function acharCartorioPorNome(
  nome: string,
  cartorios: CartorioApi[],
): CartorioApi | undefined {
  const procurado = nome.trim();
  return cartorios.find(cartorio => cartorio.nome === procurado);
}
