import { useId, useRef, useState, type FormEvent } from 'react';
import formLayouts from './form-layouts.json';
import { screens, type Entity, type RecordData } from './data';
import { Button } from './components';
import { TIPOS_DE_TITULO } from './adapters/titulos';
import { ErroApi, mensagemDoErro } from './api/http';
import { errosDaApiPorCampo, errosDeFormato, formatar, regraDo } from './ui/regras-dos-campos';

export type ListasDeEscolha = Record<string, string[]>;

const ESTADOS = [
  'AC', 'AL', 'AP', 'AM', 'BA', 'CE', 'DF', 'ES', 'GO',
  'MA', 'MT', 'MS', 'MG', 'PA', 'PB', 'PR', 'PE', 'PI',
  'RJ', 'RN', 'RS', 'RO', 'RR', 'SC', 'SP', 'SE', 'TO',
];

const OBRIGATORIOS = ['Número do Título', 'Número do Cheque', 'Nova Conta'];

const CAIXAS_DE_MARCAR = ['Consolidado', 'Inclusão Contínua'];

const ehDinheiro = (rotulo: string) => /^(Valor|Limite|Acréscimo)/.test(rotulo);

const ehInteiro = (rotulo: string) => rotulo === 'Entrega';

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
  listas?: ListasDeEscolha;
  onSave: (values: Record<string, string>) => void;
  onClose: () => void;
  bankOnly?: boolean;
  erro?: unknown;
  salvando?: boolean;
  camposSomenteLeitura?: string[];
}) {
  const prefixo = useId();
  const formulario = useRef<HTMLFormElement>(null);

  const layout = bankOnly
    ? [{ fields: ['Número', 'Banco'], separatorAfter: false }]
    : formLayouts[entity];
  const principal = bankOnly ? 'Banco' : screens[entity].primary;
  const rotulos = layout.flatMap(linha => linha.fields);

  const [values, setValues] = useState<Record<string, string>>(() => {
    const iniciais: Record<string, string> = { Tipo: TIPOS_DE_TITULO.DUPLICATA, ...record };
    for (const rotulo of rotulos) {
      if (iniciais[rotulo]) iniciais[rotulo] = formatar(rotulo, iniciais[rotulo]);
    }
    return iniciais;
  });
  const [errosLocais, setErrosLocais] = useState<Record<string, string>>({});
  const [corrigidos, setCorrigidos] = useState<string[]>([]);
  const [erroJaVisto, setErroJaVisto] = useState<unknown>(erro);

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
  const errosPorCampo: Record<string, string> = { ...errosDaApi, ...errosLocais };
  const camposComErro = rotulos.filter(rotulo => errosPorCampo[rotulo]);

  function mensagemGeral(): string {
    if (camposComErro.length === 1) {
      return `${camposComErro[0]}: ${errosPorCampo[camposComErro[0]]}`;
    }
    if (camposComErro.length > 1) {
      return `Corrija os campos destacados: ${camposComErro.join(', ')}.`;
    }
    if (daApi.semCampo.length) return daApi.semCampo.join(' ');
    if (erro instanceof ErroApi && erro.campos.length) return '';
    return erro ? mensagemDoErro(erro) : '';
  }

  function opcoes(rotulo: string): string[] | null {
    if (rotulo === 'Estado') return ESTADOS;
    if (rotulo === 'Tipo') return Object.values(TIPOS_DE_TITULO);

    return listas[rotulo] ?? null;
  }

  function validar(): Record<string, string> {
    const erros = errosDeFormato(rotulos, values);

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
      formulario.current
        ?.querySelector<HTMLElement>(`[data-rotulo="${CSS.escape(primeiro)}"]`)
        ?.focus();
      return;
    }

    const limpos = Object.entries(values).map(([chave, valor]) => [chave, valor.trim()]);
    onSave(Object.fromEntries(limpos));

    if (values['Inclusão Contínua'] === 'Sim') {
      setValues({
        'Conta Superior': values['Conta Superior'] || '',
        'Inclusão Contínua': 'Sim',
      });
    }
  }

  function tipoDoCampo(rotulo: string): string {
    if (ehData(rotulo)) return 'date';
    if (ehDinheiro(rotulo)) return 'number';
    if (ehInteiro(rotulo)) return 'number';
    if (rotulo === 'Telefone') return 'tel';
    return 'text';
  }

  function campo(rotulo: string) {
    const id = `${prefixo}-${rotulo}`;
    const escolhas = opcoes(rotulo);
    const obrigatorio = ehObrigatorio(rotulo);
    const ehCaixa = CAIXAS_DE_MARCAR.includes(rotulo);
    const travado = camposSomenteLeitura.includes(rotulo);

    const regra = regraDo(rotulo);
    const problema = errosPorCampo[rotulo];
    const idDoAviso = `${id}-erro`;

    const guardar = (valor: string) => {
      setValues(anteriores => ({ ...anteriores, [rotulo]: formatar(rotulo, valor) }));
      setErrosLocais(anteriores => {
        const restantes = { ...anteriores };
        delete restantes[rotulo];
        return restantes;
      });
      setCorrigidos(anteriores => [...anteriores, rotulo]);
    };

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
