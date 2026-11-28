/**
 * Formato, limite e validação de cada campo dos formulários.
 *
 * O formulário é um só para todas as telas (RecordForm) e identifica os
 * campos pelo rótulo. Por isso as regras também são indexadas pelo rótulo,
 * e moram aqui, num lugar só, em vez de espalhadas pelas telas.
 *
 * Os limites são os tamanhos das colunas no banco de cada microsserviço
 * (migrations do Flyway). Sem eles o usuário digitava um CPF de 21 dígitos,
 * a API recusava e a tela não dizia qual campo estava errado.
 *
 * As máscaras formatam enquanto o usuário digita: ele pode digitar só os
 * números, e o campo já sai no formato em que é gravado (000.000.000-00).
 */

import type { CampoInvalido } from '../api/http';

export type RegraDeCampo = {
  /** Quantidade máxima de caracteres, já com a máscara. */
  maximo?: number;
  /** Reformata o texto digitado. Deve dar o mesmo resultado se aplicada duas vezes. */
  mascara?: (valor: string) => string;
  /** Devolve a mensagem de erro, ou null quando o valor é válido. Só roda com o campo preenchido. */
  validar?: (valor: string) => string | null;
  /** Teclado sugerido no celular. */
  modoDeEntrada?: 'numeric' | 'tel' | 'email';
  /** Exemplo do formato, exibido dentro do campo vazio. */
  exemplo?: string;
};

const digitos = (valor: string) => valor.replace(/\D/g, '');

/**
 * Aplica um molde em que cada `0` é um dígito: ('75690000', '00000-000')
 * resulta em '75690-000'. Para no último dígito digitado, para o usuário não
 * ver um traço ou parêntese sobrando no fim enquanto digita.
 */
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

/** CPF até 11 dígitos; a partir do 12º, o campo passa a ser CNPJ. */
export function mascaraDocumento(valor: string): string {
  const numeros = digitos(valor).slice(0, 14);
  return numeros.length <= 11
    ? moldar(numeros, '000.000.000-00')
    : moldar(numeros, '00.000.000/0000-00');
}

export function mascaraCep(valor: string): string {
  return moldar(digitos(valor).slice(0, 8), '00000-000');
}

/** Fixo com 10 dígitos, (64) 3465-1900; celular com 11, (64) 99999-0000. */
export function mascaraTelefone(valor: string): string {
  const numeros = digitos(valor).slice(0, 11);
  return numeros.length <= 10
    ? moldar(numeros, '(00) 0000-0000')
    : moldar(numeros, '(00) 00000-0000');
}

/** Só números, até o limite dado. */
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

/** Regras por rótulo. Campo sem entrada aqui não tem limite nem máscara. */
export const REGRAS: Record<string, RegraDeCampo> = {
  // Pessoa (pessoa-service)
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
  // Contato é o nome de quem atender na empresa, como no livro, e não um telefone.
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

  // Banco e cartório (conta-receber-service)
  Número: { maximo: 4, mascara: somenteDigitos(4), modoDeEntrada: 'numeric', exemplo: '0000' },
  Banco: { maximo: 60 },
  'Nome do Cartório': { maximo: 60 },

  // Plano de contas e lançamentos (plano-conta-service)
  'Descrição da Conta': { maximo: 60 },

  // Títulos, despesas, cheques e remessas
  'Número do Título': { maximo: 20 },
  'Número do Cheque': { maximo: 10, mascara: somenteDigitos(10), modoDeEntrada: 'numeric' },
  Descrição: { maximo: 80 },
  Observação: { maximo: 255 },
};

/** Regra de um campo; vazia quando o campo não tem nenhuma. */
export function regraDo(rotulo: string): RegraDeCampo {
  return REGRAS[rotulo] ?? {};
}

/** Aplica a máscara e o limite do campo ao texto digitado. */
export function formatar(rotulo: string, valor: string): string {
  const regra = regraDo(rotulo);
  const formatado = regra.mascara ? regra.mascara(valor) : valor;
  return regra.maximo ? formatado.slice(0, regra.maximo) : formatado;
}

/** Erros de formato dos campos preenchidos, indexados pelo rótulo. */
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

// ---------------------------------------------------------------------------
// Erros de campo devolvidos pela API
// ---------------------------------------------------------------------------

/**
 * Rótulos possíveis para cada campo da API.
 *
 * A API responde com o nome do campo no corpo JSON ("documento",
 * "telefones[0].numero"); a tela precisa do rótulo ("CPF / CNPJ",
 * "Telefone"). Um mesmo campo da API aparece com rótulos diferentes em
 * formulários diferentes ("valor" é "Valor do Título" num título e "Valor"
 * num cheque); por isso a lista tem candidatos, e vale o primeiro que
 * existe no formulário aberto.
 */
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

/**
 * Distribui os erros de campo da API pelos campos do formulário.
 *
 * O que não corresponde a nenhum campo visível (por exemplo um campo que a
 * tela monta sozinha, como `papeis`) volta em `semCampo`, para a mensagem
 * geral mostrar mesmo assim, em vez de sumir.
 */
export function errosDaApiPorCampo(
  campos: CampoInvalido[],
  rotulosDoFormulario: string[],
): { porCampo: Record<string, string>; semCampo: string[] } {
  const porCampo: Record<string, string> = {};
  const semCampo: string[] = [];

  for (const { campo, mensagem } of campos) {
    // "telefones[0].numero" -> "telefones.numero"
    const chave = campo.replace(/\[\d+\]/g, '');
    const rotulo = ROTULOS_DA_API[chave]?.find(candidato => rotulosDoFormulario.includes(candidato));
    if (rotulo) {
      // Se dois erros caem no mesmo campo, o primeiro basta para o usuário corrigir.
      porCampo[rotulo] ??= mensagem;
    } else {
      semCampo.push(mensagem);
    }
  }

  return { porCampo, semCampo };
}
