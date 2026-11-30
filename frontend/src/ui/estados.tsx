import { Button } from '../components';

export function Carregando({ mensagem = 'Carregando…' }: { mensagem?: string }) {
  return (
    <p className="estado-carregando" role="status">
      {mensagem}
    </p>
  );
}

export function Erro({ mensagem, onTentarNovamente }: { mensagem: string; onTentarNovamente?: () => void }) {
  return (
    <div className="estado-erro" role="alert">
      <p>{mensagem}</p>
      {onTentarNovamente && <Button onClick={onTentarNovamente}>Tentar novamente</Button>}
    </div>
  );
}

export function Vazio({ mensagem }: { mensagem: string }) {
  return <p className="estado-vazio">{mensagem}</p>;
}
