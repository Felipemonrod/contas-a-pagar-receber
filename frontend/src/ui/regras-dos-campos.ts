import type { CampoInvalido } from '../api/http';

export type RegraDeCampo = {
  maximo?: number;
  mascara?: (valor: string) => string;
  validar?: (valor: string) => string | null;
  modoDeEntrada?: 'numeric' | 'tel' | 'email';
  exemplo?: string;
};

const digitos = (valor: string) => valor.replace(/\D/g, '');

function moldar(numeros: string, molde: string): string {
  let resultado = '';
  let posicao = 0;
  for (const simbolo of molde) {
    if (posicao >= numeros.length) break;
    if (simbolo === '0') {
      resultado += numeros[posicao];
      posicao += 1;
    } else {
      resultado += simbolo;
    }
  }
  return resultado;
}

export function mascaraDocumento(valor: string): string {
  const numeros = digitos(valor).slice(0, 14);
  return numeros.length <= 11
    ? moldar(numeros, '000.000.000-00')
    : moldar(numeros, '00.000.000/0000-00');
}

export function mascaraCep(valor: string): string {
  return moldar(digitos(valor).slice(0, 8), '00000-000');
}

export function mascaraTelefone(valor: string): string {
  const numeros = digitos(valor).slice(0, 11);
  return numeros.length <= 10
    ? moldar(numeros, '(00) 0000-0000')
    : moldar(numeros, '(00) 00000-0000');
}

const somenteDigitos = (limite: number) => (valor: string) => digitos(valor).slice(0, limite);

const REGRA_TELEFONE: RegraDeCampo = {
  maximo: 15,
  mascara: mascaraTelefone,
  modoDeEntrada: 'tel',
  exemplo: '(00) 00000-0000',
  validar: valor =>
    [10, 11].includes(digitos(valor).length)
      ? null
      : 'Informe o DDD e o número, com 10 ou 11 dígitos.',
};

export const REGRAS: Record<string, RegraDeCampo> = {
  Cliente: { maximo: 100 },
  Fornecedor: { maximo: 100 },
  'CPF / CNPJ': {
    maximo: 18,
    mascara: mascaraDocumento,
    modoDeEntrada: 'numeric',
    exemplo: 'CPF ou CNPJ, só os números',
    validar: valor =>
      [11, 14].includes(digitos(valor).length)
        ? null
        : 'Informe um CPF com 11 dígitos ou um CNPJ com 14.',
  },
  'Inscrição Estadual': { maximo: 15 },
  Endereço: { maximo: 120 },
  Cidade: { maximo: 80 },
  CEP: {
    maximo: 9,
    mascara: mascaraCep,
    modoDeEntrada: 'numeric',
    exemplo: '00000-000',
    validar: valor => (digitos(valor).length === 8 ? null : 'O CEP tem 8 dígitos.'),
  },
  Telefone: REGRA_TELEFONE,
  Ramal: { maximo: 6, mascara: somenteDigitos(6), modoDeEntrada: 'numeric' },
  Contato: { maximo: 50, exemplo: 'Nome da pessoa de contato' },
  Internet: {
    maximo: 80,
    modoDeEntrada: 'email',
    exemplo: 'nome@empresa.com.br',
    validar: valor =>
      /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(valor) ? null : 'Informe um e-mail válido, como nome@empresa.com.br.',
  },
  'Pagamento (dias)': { maximo: 20 },
  Desconto: { maximo: 20 },
  Vendedor: { maximo: 50 },

  Número: { maximo: 4, mascara: somenteDigitos(4), modoDeEntrada: 'numeric', exemplo: '0000' },
  Banco: { maximo: 60 },
  'Nome do Cartório': { maximo: 60 },

  'Descrição da Conta': { maximo: 60 },

  'Número do Título': { maximo: 20 },
  'Número do Cheque': { maximo: 10, mascara: somenteDigitos(10), modoDeEntrada: 'numeric' },
  Descrição: { maximo: 80 },
  Observação: { maximo: 255 },
};

export function regraDo(rotulo: string): RegraDeCampo {
  return REGRAS[rotulo] ?? {};
}

export function formatar(rotulo: string, valor: string): string {
  const regra = regraDo(rotulo);
  const formatado = regra.mascara ? regra.mascara(valor) : valor;
  return regra.maximo ? formatado.slice(0, regra.maximo) : formatado;
}

export function errosDeFormato(
  rotulos: string[],
  valores: Record<string, string>,
): Record<string, string> {
  const erros: Record<string, string> = {};
  for (const rotulo of rotulos) {
    const valor = (valores[rotulo] ?? '').trim();
    const problema = valor ? regraDo(rotulo).validar?.(valor) : null;
    if (problema) erros[rotulo] = problema;
  }
  return erros;
}

const ROTULOS_DA_API: Record<string, string[]> = {
  nome: ['Cliente', 'Fornecedor', 'Nome do Cartório', 'Banco'],
  documento: ['CPF / CNPJ'],
  inscricaoEstadual: ['Inscrição Estadual'],
  email: ['Internet'],
  contato: ['Contato'],
  condicaoPagamento: ['Pagamento (dias)'],
  descontoNegociado: ['Desconto'],
  prazoEntregaDias: ['Entrega'],
  vendedor: ['Vendedor'],
  'telefones.numero': ['Telefone'],
  'telefones.ramal': ['Ramal'],
  telefone: ['Telefone'],
  'enderecos.logradouro': ['Endereço'],
  'enderecos.numero': ['Endereço'],
  'enderecos.cep': ['CEP'],
  'enderecos.cidade': ['Cidade'],
  'enderecos.uf': ['Estado'],
  codigo: ['Número', 'Nova Conta'],
  descricao: ['Descrição da Conta', 'Descrição'],
  numeroTitulo: ['Número do Título'],
  numeroCheque: ['Número do Cheque'],
  valor: ['Valor do Título', 'Valor'],
  valorPrevisto: ['Valor Previsto'],
  previsaoPagamento: ['Previsão de Pagamento'],
  emissao: ['Data de Emissão', 'Emissão'],
  vencimento: ['Data de Vencimento'],
  deposito: ['Data para Depósito'],
  desconto: ['Valor do Desconto'],
  validadeDesconto: ['Validade do Desconto'],
  acrescimoDia: ['Acréscimo por Dia'],
  observacao: ['Observação'],
  data: ['Data'],
  dataRemessa: ['Remessa'],
};

export function errosDaApiPorCampo(
  campos: CampoInvalido[],
  rotulosDoFormulario: string[],
): { porCampo: Record<string, string>; semCampo: string[] } {
  const porCampo: Record<string, string> = {};
  const semCampo: string[] = [];

  for (const { campo, mensagem } of campos) {
    const chave = campo.replace(/\[\d+\]/g, '');
    const rotulo = ROTULOS_DA_API[chave]?.find(candidato => rotulosDoFormulario.includes(candidato));
    if (rotulo) {
      porCampo[rotulo] ??= mensagem;
    } else {
      semCampo.push(mensagem);
    }
  }

  return { porCampo, semCampo };
}
