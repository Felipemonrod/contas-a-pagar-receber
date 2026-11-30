import type {
  EnderecoNovo,
  Papel,
  PessoaApi,
  PessoaNova,
  TelefoneNovo,
} from '../api/tipos';
import type { RecordData } from '../data';

const CAMPO_NOME: Record<Papel, string> = {
  CLIENTE: 'Cliente',
  FORNECEDOR: 'Fornecedor',
};

const TAMANHO_MAXIMO_RAMAL = 6;

export function indiceDoTelefoneExibido(telefones: { tipo: string }[]): number {
  const comercial = telefones.findIndex(item => item.tipo === 'COMERCIAL');
  return comercial === -1 ? (telefones.length ? 0 : -1) : comercial;
}

export function indiceDoEnderecoExibido(enderecos: { principal: boolean }[]): number {
  const principal = enderecos.findIndex(item => item.principal);
  return principal === -1 ? (enderecos.length ? 0 : -1) : principal;
}

export function juntarEndereco(logradouro: string, numero: string | null): string {
  return numero && numero.trim() ? `${logradouro}, ${numero}` : logradouro;
}

export function separarEndereco(endereco: string): { logradouro: string; numero?: string } {
  const posicao = endereco.lastIndexOf(',');
  if (posicao === -1) return { logradouro: endereco.trim() };

  const inicio = endereco.slice(0, posicao).trim();
  const fim = endereco.slice(posicao + 1).trim();

  if (!inicio || !/^\d+[A-Za-z]?$/.test(fim)) return { logradouro: endereco.trim() };
  return { logradouro: inicio, numero: fim };
}

export function pessoaParaRegistro(pessoa: PessoaApi, papel: Papel): RecordData {
  const telefone = pessoa.telefones[indiceDoTelefoneExibido(pessoa.telefones)];
  const endereco = pessoa.enderecos[indiceDoEnderecoExibido(pessoa.enderecos)];

  return {
    id: String(pessoa.id),
    Registro: String(pessoa.id),
    [CAMPO_NOME[papel]]: pessoa.nome,
    'CPF / CNPJ': pessoa.documento,
    'Inscrição Estadual': pessoa.inscricaoEstadual ?? '',
    Contato: pessoa.contato ?? '',
    'Pagamento (dias)': pessoa.condicaoPagamento ?? '',
    Desconto: pessoa.descontoNegociado ?? '',
    Entrega: pessoa.prazoEntregaDias === null ? '' : String(pessoa.prazoEntregaDias),
    Vendedor: pessoa.vendedor ?? '',
    Internet: pessoa.email ?? '',
    Endereço: endereco ? juntarEndereco(endereco.logradouro, endereco.numero) : '',
    Cidade: endereco?.cidade ?? '',
    Estado: endereco?.uf ?? '',
    CEP: endereco?.cep ?? '',
    Telefone: telefone?.numero ?? '',
    Ramal: telefone?.ramal ?? '',
  };
}

export function registroParaPessoa(
  valores: Record<string, string>,
  papel: Papel,
  pessoaAtual?: PessoaApi,
): PessoaNova {
  const campo = (nome: string): string => (valores[nome] ?? '').trim();

  const opcional = (nome: string, atual?: string | null): string | undefined => {
    if (!(nome in valores)) return atual ?? undefined;
    return campo(nome) || undefined;
  };

  const telefoneExibido = indiceDoTelefoneExibido(pessoaAtual?.telefones ?? []);
  const enderecoExibido = indiceDoEnderecoExibido(pessoaAtual?.enderecos ?? []);

  function prazoDeEntrega(atual?: number | null): number | undefined {
    if (!('Entrega' in valores)) return atual ?? undefined;
    const digitado = campo('Entrega');
    if (!digitado) return undefined;
    const numero = Number(digitado);
    return Number.isFinite(numero) && numero >= 0 ? numero : undefined;
  }

  const telefones: TelefoneNovo[] = (pessoaAtual?.telefones ?? []).map(telefone => ({
    numero: telefone.numero,
    ramal: telefone.ramal ?? undefined,
    tipo: telefone.tipo,
  }));
  const digitado: TelefoneNovo | null = campo('Telefone')
    ? {
        numero: campo('Telefone'),
        ramal: campo('Ramal').slice(0, TAMANHO_MAXIMO_RAMAL) || undefined,
        tipo: pessoaAtual?.telefones[telefoneExibido]?.tipo,
      }
    : null;
  if (telefoneExibido === -1) {
    if (digitado) telefones.push(digitado);
  } else if (digitado) {
    telefones.splice(telefoneExibido, 1, digitado);
  } else {
    telefones.splice(telefoneExibido, 1);
  }

  const enderecos: EnderecoNovo[] = (pessoaAtual?.enderecos ?? []).map(endereco => ({
    logradouro: endereco.logradouro,
    numero: endereco.numero ?? undefined,
    complemento: endereco.complemento ?? undefined,
    bairro: endereco.bairro ?? undefined,
    cep: endereco.cep ?? undefined,
    cidade: endereco.cidade,
    uf: endereco.uf,
    principal: endereco.principal,
  }));
  if (campo('Endereço') && campo('Cidade') && campo('Estado')) {
    const { logradouro, numero } = separarEndereco(campo('Endereço'));
    const anterior = enderecoExibido === -1 ? undefined : pessoaAtual?.enderecos[enderecoExibido];
    const editado: EnderecoNovo = {
      logradouro,
      numero,
      complemento: anterior?.complemento ?? undefined,
      bairro: anterior?.bairro ?? undefined,
      cep: opcional('CEP'),
      cidade: campo('Cidade'),
      uf: campo('Estado'),
      principal: true,
    };
    if (enderecoExibido === -1) enderecos.push(editado);
    else enderecos.splice(enderecoExibido, 1, editado);
  } else if (enderecoExibido !== -1) {
    enderecos.splice(enderecoExibido, 1);
  }

  return {
    nome: campo(CAMPO_NOME[papel]),
    documento: campo('CPF / CNPJ'),
    papeis: pessoaAtual ? [...new Set([...pessoaAtual.papeis, papel])] : [papel],
    inscricaoEstadual: opcional('Inscrição Estadual', pessoaAtual?.inscricaoEstadual),
    email: opcional('Internet', pessoaAtual?.email),
    contato: opcional('Contato', pessoaAtual?.contato),
    condicaoPagamento: opcional('Pagamento (dias)', pessoaAtual?.condicaoPagamento),
    descontoNegociado: opcional('Desconto', pessoaAtual?.descontoNegociado),
    prazoEntregaDias: prazoDeEntrega(pessoaAtual?.prazoEntregaDias),
    vendedor: opcional('Vendedor', pessoaAtual?.vendedor),
    telefones,
    enderecos,
  };
}
