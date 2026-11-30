export const BASE_URL: string = import.meta.env.VITE_API_URL ?? 'http://localhost:9500/api';

export type CampoInvalido = {
  campo: string;
  mensagem: string;
};

export type CorpoDeErro = {
  timestamp: string;
  status: number;
  erro: string;
  mensagem: string;
  campos: CampoInvalido[];
};

export class ErroApi extends Error {
  readonly status: number;
  readonly codigo: string;
  readonly campos: CampoInvalido[];

  constructor(corpo: CorpoDeErro) {
    super(corpo.mensagem);
    this.name = 'ErroApi';
    this.status = corpo.status;
    this.codigo = corpo.erro;
    this.campos = corpo.campos;
  }
}

export class ErroDeRede extends Error {
  constructor() {
    super(
      'Nao foi possivel falar com o servidor. ' +
        `Verifique se a API esta rodando em ${BASE_URL}.`,
    );
    this.name = 'ErroDeRede';
  }
}

function pareceCorpoDeErro(valor: unknown): valor is CorpoDeErro {
  if (typeof valor !== 'object' || valor === null) return false;
  const possivel = valor as Partial<CorpoDeErro>;
  return typeof possivel.mensagem === 'string' && typeof possivel.status === 'number';
}

async function lerCorpo(resposta: Response): Promise<unknown> {
  const texto = await resposta.text();
  if (!texto) return null;
  try {
    return JSON.parse(texto) as unknown;
  } catch {
    return null;
  }
}

type Requisicao = {
  metodo?: 'GET' | 'POST' | 'PUT' | 'DELETE';
  corpo?: unknown;
};

export async function requisitar<T>(caminho: string, opcoes: Requisicao = {}): Promise<T> {
  const { metodo = 'GET', corpo } = opcoes;

  let resposta: Response;
  try {
    resposta = await fetch(`${BASE_URL}${caminho}`, {
      method: metodo,
      headers: corpo === undefined ? {} : { 'Content-Type': 'application/json' },
      body: corpo === undefined ? undefined : JSON.stringify(corpo),
    });
  } catch {
    throw new ErroDeRede();
  }

  const conteudo = await lerCorpo(resposta);

  if (!resposta.ok) {
    if (pareceCorpoDeErro(conteudo)) throw new ErroApi(conteudo);
    throw new ErroApi({
      timestamp: new Date().toISOString(),
      status: resposta.status,
      erro: 'ERRO_INESPERADO',
      mensagem: `O servidor respondeu com erro ${resposta.status}.`,
      campos: [],
    });
  }

  return conteudo as T;
}

export function mensagemDoErro(erro: unknown): string {
  if (erro instanceof ErroApi || erro instanceof ErroDeRede) return erro.message;
  if (erro instanceof Error) return erro.message;
  return 'Ocorreu um erro inesperado.';
}
