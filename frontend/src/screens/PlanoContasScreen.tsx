import { useState } from 'react';
import { Button, Modal } from '../components';
import { RecordForm, type ListasDeEscolha } from '../RecordForm';
import { screens, type RecordData } from '../data';
import { useRecurso } from '../hooks/useRecurso';
import {
  atualizarPlanoConta,
  criarPlanoConta,
  excluirPlanoConta,
  listarArvore,
} from '../api/plano-contas';
import { mensagemDoErro } from '../api/http';
import {
  achatarArvore,
  planoContaParaRegistro,
  registroParaPlanoConta,
} from '../adapters/plano-contas';
import type { PlanoContaApi } from '../api/tipos';
import { Carregando, Erro, Vazio } from '../ui/estados';

type Janela =
  | { tipo: 'incluir' }
  | { tipo: 'editar'; conta: PlanoContaApi }
  | { tipo: 'excluir'; conta: PlanoContaApi }
  | null;

const RECUO_POR_NIVEL = 22;

export function PlanoContasScreen({
  onAviso,
}: {
  onAviso: (mensagem: string) => void;
}) {
  const config = screens.plano;

  const [janela, setJanela] = useState<Janela>(null);
  const [selecionada, setSelecionada] = useState<number>();
  const [fechadas, setFechadas] = useState<string[]>([]);
  const [salvando, setSalvando] = useState(false);
  const [erroDoFormulario, setErroDoFormulario] = useState<unknown>('');

  const recurso = useRecurso(() => listarArvore(), 'plano-contas');
  const arvore = recurso.dados ?? [];

  const todas = achatarArvore(arvore);

  function abrirEdicao(conta: PlanoContaApi) {
    setErroDoFormulario('');
    setJanela({ tipo: 'editar', conta });
  }

  async function gravar(valores: Record<string, string>) {
    if (!janela) return;
    const editando = janela.tipo === 'editar' ? janela.conta : undefined;

    setSalvando(true);
    setErroDoFormulario('');
    try {
      const corpo = registroParaPlanoConta(valores);
      const salva = editando
        ? await atualizarPlanoConta(editando.id, corpo)
        : await criarPlanoConta(corpo);

      setSelecionada(salva.id);
      onAviso(editando ? 'Categoria atualizada.' : 'Categoria cadastrada.');
      recurso.recarregar();

      if (valores['Inclusão Contínua'] === 'Sim') setJanela({ tipo: 'incluir' });
      else setJanela(null);
    } catch (problema: unknown) {
      setErroDoFormulario(problema);
    } finally {
      setSalvando(false);
    }
  }

  async function excluir(conta: PlanoContaApi) {
    setSalvando(true);
    try {
      await excluirPlanoConta(conta.id);
      setJanela(null);
      setSelecionada(undefined);
      onAviso(`Categoria ${conta.codigo} excluída.`);
      recurso.recarregar();
    } catch (problema: unknown) {
      setJanela(null);
      onAviso(mensagemDoErro(problema));
    } finally {
      setSalvando(false);
    }
  }

  function desenharConta(conta: PlanoContaApi, nivel: number) {
    const temSubcontas = conta.subcontas.length > 0;
    const aberta = !fechadas.includes(conta.codigo);
    const recuo = { paddingLeft: `${nivel * RECUO_POR_NIVEL}px` };

    return (
      <li key={conta.id}>
        {temSubcontas ? (
          <button
            type="button"
            className="tree-branch"
            style={recuo}
            aria-expanded={aberta}
            onClick={() =>
              setFechadas(anteriores =>
                aberta
                  ? [...anteriores, conta.codigo]
                  : anteriores.filter(codigo => codigo !== conta.codigo),
              )
            }
            onDoubleClick={() => abrirEdicao(conta)}
          >
            <span aria-hidden="true">{aberta ? '▾' : '▸'}</span>{' '}
            {`${conta.codigo}　${conta.descricao}`}
          </button>
        ) : (
          <button
            className={`tree-leaf ${selecionada === conta.id ? 'is-selected' : ''}`}
            style={recuo}
            onClick={() => setSelecionada(conta.id)}
            onDoubleClick={() => abrirEdicao(conta)}
          >
            {`${conta.codigo}　${conta.descricao}`}
            {conta.consolidada && <span className="marca-consolidada">consolidada</span>}
          </button>
        )}

        {temSubcontas && aberta && (
          <ul>{conta.subcontas.map(sub => desenharConta(sub, nivel + 1))}</ul>
        )}
      </li>
    );
  }

  function conteudo() {
    if (recurso.carregando) return <Carregando mensagem="Carregando plano de contas…" />;
    if (recurso.erro) {
      return <Erro mensagem={recurso.erro} onTentarNovamente={recurso.recarregar} />;
    }
    if (!arvore.length) {
      return <Vazio mensagem="Nenhuma categoria cadastrada. Use Inclusão para criar a primeira." />;
    }
    return (
      <div className="account-tree" aria-label="Estrutura de contas">
        <ul>{arvore.map(conta => desenharConta(conta, 0))}</ul>
      </div>
    );
  }

  const listas: ListasDeEscolha = {
    'Conta Superior': todas.map(({ conta }) => conta.codigo),
  };

  const registroEmEdicao: RecordData | undefined =
    janela?.tipo === 'editar' ? planoContaParaRegistro(janela.conta) : undefined;

  function acionar(rotulo: string) {
    if (rotulo === 'Inclusão') {
      setErroDoFormulario('');
      setJanela({ tipo: 'incluir' });
      return;
    }

    const conta = todas.find(({ conta: c }) => c.id === selecionada)?.conta;
    if (!conta) {
      onAviso('Selecione uma categoria primeiro.');
      return;
    }
    setJanela({ tipo: 'excluir', conta });
  }

return (
    <>
      <div className="toolbar inset-panel" aria-label={`Ações de ${config.heading}`}>
        <div className="toolbar-buttons">
          {config.actions.map((rotulo, indice) => (
            <Button
              key={rotulo}
              primary={indice === 0}
              disabled={recurso.carregando}
              onClick={() => acionar(rotulo)}
            >
              {rotulo}
            </Button>
          ))}
        </div>
      </div>

      {conteudo()}

      {(janela?.tipo === 'incluir' || janela?.tipo === 'editar') && (
        <Modal title={config.modal} onClose={() => setJanela(null)}>
          <RecordForm
            entity="plano"
            record={registroEmEdicao}
            listas={listas}
            onSave={gravar}
            onClose={() => setJanela(null)}
            erro={erroDoFormulario}
            salvando={salvando}
          />
        </Modal>
      )}

      {janela?.tipo === 'excluir' && (
        <Modal title="Confirmar Exclusão" compact onClose={() => setJanela(null)}>
          <div className="form-body">
            <p>Confirma a exclusão desta categoria? Só é possível se ela não tiver subcontas.</p>
            <strong>
              {janela.conta.codigo} — {janela.conta.descricao}
            </strong>
          </div>
          <footer className="modal-footer">
            <Button onClick={() => setJanela(null)} disabled={salvando}>
              Não
            </Button>
            <Button primary onClick={() => void excluir(janela.conta)} disabled={salvando}>
              Sim, excluir
            </Button>
          </footer>
        </Modal>
      )}
    </>
  );
}
