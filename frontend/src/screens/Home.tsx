import { groups } from '../data';

const TITULOS: Record<string, string> = {
  CADASTRO: 'Cadastro',
  'PLANO DE CONTAS': 'Plano de Contas',
  'CONTAS A PAGAR': 'Contas a Pagar',
  'CONTAS A RECEBER': 'Contas a Receber',
};

export function Home() {
  return (
    <div className="home-grid">
      {groups.slice(0, 4).map(group => (
        <section className="home-card" key={group.title}>
          <h2>{TITULOS[group.title] ?? group.title}</h2>
          <div>
            {group.items.map(([key, label]) => (
              <a className="delphi-button" href={`#/${key}`} key={key}>
                <span>{label}</span>
              </a>
            ))}
          </div>
        </section>
      ))}
    </div>
  );
}
