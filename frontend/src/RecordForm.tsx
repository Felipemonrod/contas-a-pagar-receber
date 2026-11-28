/**
 * Formulário genérico de cadastro, usado por todas as telas.
 *
 * Não existe um formulário por tela: existe um só, que monta os campos a
 * partir de `form-layouts.json`, onde está o agrupamento extraído do Figma.
 * Cada entrada desse arquivo descreve as linhas do formulário e os campos de
 * cada linha, e é daí que saem os separadores pretos do protótipo.
 *
 * O componente não conhece a API. Ele devolve os valores digitados em
 * `onSave`, e quem traduz para o formato da API é o adapter da tela.
 */

import { useId, useRef, useState, type FormEvent } from 'react';
import formLayouts from './form-layouts.json';
import { screens, type Entity, type RecordData } from './data';
import { Button } from './components';
import { TIPOS_DE_TITULO } from './adapters/titulos';
import { ErroApi, mensagemDoErro } from './api/http';
import { errosDaApiPorCampo, errosDeFormato, formatar, regraDo } from './ui/regras-dos-campos';

/** Opções de um campo de escolha, indexadas pelo rótulo que a tela usa. */
export type ListasDeEscolha = Record<string, string[]>;

/** Unidades da federação, para o campo Estado. */
const ESTADOS = [
  'AC', 'AL', 'AP', 'AM', 'BA', 'CE', 'DF', 'ES', 'GO',
  'MA', 'MT', 'MS', 'MG', 'PA', 'PB', 'PR', 'PE', 'PI',
  'RJ', 'RN', 'RS', 'RO', 'RR', 'SC', 'SP', 'SE', 'TO',
];

/** Campos que, além do principal, a tela exige. */
const OBRIGATORIOS = ['Número do Título', 'Número do Cheque', 'Nova Conta'];

/** Campos desenhados como caixa de marcar, e não como campo de texto. */
const CAIXAS_DE_MARCAR = ['Consolidado', 'Inclusão Contínua'];

/**
 * O rotulo indica um valor em dinheiro?
 *
 * 'Desconto' sozinho NAO entra: no cadastro de fornecedor ele e o desconto
 * negociado, um texto livre como '5% a vista'. O desconto em dinheiro dos
 * titulos se chama 'Valor do Desconto' e entra pelo 'Valor'.
 */
const ehDinheiro = (rotulo: string) => /^(Valor|Limite|Acréscimo)/.test(rotulo);

/** O rotulo indica uma quantidade inteira, sem centavos? */
const ehInteiro = (rotulo: string) => rotulo === 'Entrega';

/** O rótulo indica uma data? */
const ehData = (rotulo: string) =>
  /^(Data|Emissão$|Previsão|Validade|Remessa$|Protesto$|Baixa$)/.test(rotulo);

export function RecordForm({
  entity,
  record,
  listas = {},
  onSave,
  onClose,
  bankOnly = false,
  erro = '',
  salvando = false,
  camposSomenteLeitura = [],
}: {
  entity: Entity;
  record?: RecordData;
  /**
   * Opções dos campos de escolha, indexadas pelo rótulo do campo.
   *
   * Cada tela passa só o que o seu formulário precisa, já vindo da API.
   * Antes isto era um `Database` inteiro, de quando os dados moravam no
   * navegador; as telas montavam um objeto de mentira só para preencher
   * dois campos.
   */
  listas?: ListasDeEscolha;
  onSave: (values: Record<string, string>) => void;
  onClose: () => void;
  /** Modo reduzido do cadastro de banco, com apenas número e nome. */
  bankOnly?: boolean;
  /**
   * Erro da última gravação: o próprio erro capturado pela tela, ou um texto
   * da validação dela. Quando é um 400 da API, os campos recusados vêm junto
   * e são destacados um a um no formulário.
   */
  erro?: unknown;
  /** Enquanto true, a gravação está em andamento e os botões ficam travados. */
  salvando?: boolean;
  /**
   * Campos exibidos, mas que o usuário não pode alterar.
   *
   * Serve para o caso em que a API aceita o campo no corpo e simplesmente
   * o ignora: deixá-lo editável faria o usuário acreditar numa alteração
   * que nunca acontece.
   */
  camposSomenteLeitura?: string[];
}) {
  // `useId` gera um prefixo único por formulário, para que dois formulários
  // abertos não produzam dois campos com o mesmo id.
  const prefixo = useId();
  const formulario = useRef<HTMLFormElement>(null);

  const layout = bankOnly
    ? [{ fields: ['Número', 'Banco'], separatorAfter: false }]
    : formLayouts[entity];
  const principal = bankOnly ? 'Banco' : screens[entity].primary;
  const rotulos = layout.flatMap(linha => linha.fields);

  // Um registro gravado antes das máscaras (ex.: CEP '75690000') já abre
  // no formato certo; as máscaras não mudam um valor já formatado.
  const [values, setValues] = useState<Record<string, string>>(() => {
    const iniciais: Record<string, string> = { Tipo: TIPOS_DE_TITULO.DUPLICATA, ...record };
    for (const rotulo of rotulos) {
      if (iniciais[rotulo]) iniciais[rotulo] = formatar(rotulo, iniciais[rotulo]);
    }
    return iniciais;
  });
  /** Erros da validação local, por rótulo do campo. */
  const [errosLocais, setErrosLocais] = useState<Record<string, string>>({});
  /** Campos alterados depois do último erro da API, cujo aviso já não vale. */
  const [corrigidos, setCorrigidos] = useState<string[]>([]);
  const [erroJaVisto, setErroJaVisto] = useState<unknown>(erro);

  // Um erro novo da API volta a mostrar todos os seus avisos.
  if (erro !== erroJaVisto) {
    setErroJaVisto(erro);
    setCorrigidos([]);
  }

  const daApi =
    erro instanceof ErroApi
      ? errosDaApiPorCampo(erro.campos, rotulos)
      : { porCampo: {}, semCampo: [] as string[] };
  const errosDaApi = Object.fromEntries(
    Object.entries(daApi.porCampo).filter(([rotulo]) => !corrigidos.includes(rotulo)),
  );
  /** Erro de cada campo: o local, se houver; senão, o da API. */
  const errosPorCampo: Record<string, string> = { ...errosDaApi, ...errosLocais };
  const camposComErro = rotulos.filter(rotulo => errosPorCampo[rotulo]);

  /**
   * Mensagem geral, acima dos botões. Com um campo só, repete o aviso dele;
   * com vários, lista os campos, para o usuário saber o que procurar.
   */
  function mensagemGeral(): string {
    if (camposComErro.length === 1) {
      return `${camposComErro[0]}: ${errosPorCampo[camposComErro[0]]}`;
    }
    if (camposComErro.length > 1) {
      return `Corrija os campos destacados: ${camposComErro.join(', ')}.`;
    }
    if (daApi.semCampo.length) return daApi.semCampo.join(' ');
    // Erros da API em campos que o usuário já corrigiu não são repetidos.
    if (erro instanceof ErroApi && erro.campos.length) return '';
    return erro ? mensagemDoErro(erro) : '';
  }

  /**
   * Devolve as opções de um campo de escolha, ou `null` quando o campo é de
   * digitação livre.
   *
   * Há dois tipos de lista. As fixas, que não dependem de nada — as unidades
   * da federação e os tipos de título que a API aceita. E as que vêm da API,
   * que a tela carrega e passa em `listas`, indexadas pelo rótulo do campo.
   *
   * É isso que liga as telas entre si: o fornecedor escolhido num título é um
   * fornecedor cadastrado, e não um texto digitado à mão.
   */
  function opcoes(rotulo: string): string[] | null {
    if (rotulo === 'Estado') return ESTADOS;
    // A API aceita apenas estes três tipos (migration V2 do back-end).
    if (rotulo === 'Tipo') return Object.values(TIPOS_DE_TITULO);

    return listas[rotulo] ?? null;
  }

  /**
   * Validações feitas aqui, antes de chamar a API.
   *
   * São as que não dependem do servidor para serem respondidas: evitam uma
   * ida à rede para receber de volta um erro previsível. As regras de negócio
   * continuam sendo do back-end, e as mensagens dele chegam em `mensagemErro`.
   */
  function validar(): Record<string, string> {
    const erros = errosDeFormato(rotulos, values);

    // O formulário usa `noValidate`, para todos os avisos saírem no mesmo
    // padrão, embaixo do campo; por isso o obrigatório e o negativo são
    // conferidos aqui, e não pelo balão do navegador.
    for (const rotulo of rotulos) {
      const valor = values[rotulo]?.trim() ?? '';
      if (ehObrigatorio(rotulo) && !valor) erros[rotulo] = 'Campo obrigatório.';
      if ((ehDinheiro(rotulo) || ehInteiro(rotulo)) && Number(valor) < 0) {
        erros[rotulo] = 'O valor não pode ser negativo.';
      }
    }

    if (values['Conta de Crédito'] && values['Conta de Crédito'] === values['Conta de Débito']) {
      erros['Conta de Débito'] = 'Escolha contas de crédito e débito diferentes.';
    }

    const emissao = values['Data de Emissão'];
    const vencimento = values['Data de Vencimento'];
    if (emissao && vencimento && vencimento < emissao) {
      erros['Data de Vencimento'] = 'O vencimento deve ser igual ou posterior à emissão.';
    }

    return erros;
  }

  /** Campo que precisa ser preenchido: o principal e os da lista fixa. */
  function ehObrigatorio(rotulo: string): boolean {
    return (
      rotulo === principal || OBRIGATORIOS.includes(rotulo) || (bankOnly && rotulo === 'Número')
    );
  }

  function submit(evento: FormEvent) {
    evento.preventDefault();

    const erros = validar();
    setErrosLocais(erros);
    const primeiro = rotulos.find(rotulo => erros[rotulo]);
    if (primeiro) {
      // Leva o cursor ao primeiro campo com problema.
      formulario.current
        ?.querySelector<HTMLElement>(`[data-rotulo="${CSS.escape(primeiro)}"]`)
        ?.focus();
      return;
    }

    const limpos = Object.entries(values).map(([chave, valor]) => [chave, valor.trim()]);
    onSave(Object.fromEntries(limpos));

    // "Inclusão Contínua" mantém a janela aberta para o próximo registro,
    // preservando só a conta superior, que costuma se repetir.
    if (values['Inclusão Contínua'] === 'Sim') {
      setValues({
        'Conta Superior': values['Conta Superior'] || '',
        'Inclusão Contínua': 'Sim',
      });
    }
  }

  /** Decide o tipo do `<input>` a partir do rótulo do campo. */
  function tipoDoCampo(rotulo: string): string {
    if (ehData(rotulo)) return 'date';
    if (ehDinheiro(rotulo)) return 'number';
    if (ehInteiro(rotulo)) return 'number';
    if (rotulo === 'Telefone') return 'tel';
    return 'text';
  }

  /** Desenha um campo, escolhendo entre caixa de marcar, lista e digitação. */
  function campo(rotulo: string) {
    const id = `${prefixo}-${rotulo}`;
    const escolhas = opcoes(rotulo);
    const obrigatorio = ehObrigatorio(rotulo);
    const ehCaixa = CAIXAS_DE_MARCAR.includes(rotulo);
    const travado = camposSomenteLeitura.includes(rotulo);

    const regra = regraDo(rotulo);
    const problema = errosPorCampo[rotulo];
    const idDoAviso = `${id}-erro`;

    /** Guarda o valor já formatado e tira o aviso do campo, que deixou de valer. */
    const guardar = (valor: string) => {
      setValues(anteriores => ({ ...anteriores, [rotulo]: formatar(rotulo, valor) }));
      setErrosLocais(anteriores => {
        const restantes = { ...anteriores };
        delete restantes[rotulo];
        return restantes;
      });
      setCorrigidos(anteriores => [...anteriores, rotulo]);
    };

    /** Liga o campo ao seu aviso, para o leitor de tela ler os dois juntos. */
    const acessibilidade = {
      'data-rotulo': rotulo,
      'aria-invalid': problema ? true : undefined,
      'aria-describedby': problema ? idDoAviso : undefined,
    };

    return (
      <div
        className={`field ${ehCaixa ? 'checkbox-field' : ''} ${problema ? 'field-invalido' : ''}`}
        key={rotulo}
      >
        <label htmlFor={id}>
          {rotulo}
          {obrigatorio && (
            <span className="required-mark" aria-hidden="true">
              {' '}
              *
            </span>
          )}
        </label>

        {ehCaixa && (
          <input
            id={id}
            type="checkbox"
            {...acessibilidade}
            checked={values[rotulo] === 'Sim'}
            onChange={evento => guardar(evento.target.checked ? 'Sim' : 'Não')}
          />
        )}

        {!ehCaixa && escolhas && (
          <select
            id={id}
            value={values[rotulo] || ''}
            required={obrigatorio}
            disabled={travado}
            {...acessibilidade}
            onChange={evento => guardar(evento.target.value)}
          >
            <option value="">Selecione…</option>
            {/* O valor já gravado entra na lista mesmo que não esteja mais
                entre as opções, para a edição não perdê-lo em silêncio. */}
            {[...new Set([...escolhas, ...(values[rotulo] ? [values[rotulo]] : [])])].map(
              valor => (
                <option key={valor}>{valor}</option>
              ),
            )}
          </select>
        )}

        {!ehCaixa && !escolhas && (
          <input
            id={id}
            name={rotulo}
            required={obrigatorio}
            type={tipoDoCampo(rotulo)}
            step={ehDinheiro(rotulo) ? '0.01' : ehInteiro(rotulo) ? '1' : undefined}
            min={ehDinheiro(rotulo) || ehInteiro(rotulo) ? '0' : undefined}
            maxLength={regra.maximo}
            inputMode={regra.modoDeEntrada}
            placeholder={regra.exemplo}
            readOnly={travado}
            {...acessibilidade}
            value={values[rotulo] || ''}
            onChange={evento => guardar(evento.target.value)}
          />
        )}

        {problema && (
          <span className="campo-erro" id={idDoAviso}>
            {problema}
          </span>
        )}
      </div>
    );
  }

  return (
    <form ref={formulario} onSubmit={submit} noValidate>
      <div className="form-body">
        {layout.map((linha, indice) => (
          <div
            className={`form-group ${linha.separatorAfter ? 'group-divider' : ''}`}
            key={indice}
          >
            {/* Os campos de uma linha dividem a largura em partes iguais. */}
            <div
              className="field-row"
              style={{ gridTemplateColumns: `repeat(${linha.fields.length}, minmax(0, 1fr))` }}
            >
              {linha.fields.map(campo)}
            </div>
          </div>
        ))}

        {mensagemGeral() && (
          <p className="form-error" role="alert">
            {mensagemGeral()}
          </p>
        )}
      </div>

      <footer className="modal-footer">
        <Button onClick={onClose} type="button" disabled={salvando}>
          Cancelar
        </Button>
        <Button type="submit" primary disabled={salvando}>
          {salvando
            ? 'Gravando…'
            : entity === 'clientes' || entity === 'fornecedores'
              ? 'Gravar'
              : 'OK'}
        </Button>
      </footer>
    </form>
  );
}
