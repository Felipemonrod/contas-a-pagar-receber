import { useEffect, useRef, useState } from 'react';
import { Button, Sidebar } from './components';
import { Home } from './screens/Home';
import { Reports } from './screens/Reports';
import { PessoasScreen } from './screens/PessoasScreen';
import { TitulosScreen } from './screens/TitulosScreen';
import { PlanoContasScreen } from './screens/PlanoContasScreen';
import { DespesasScreen } from './screens/DespesasScreen';
import { ChequesScreen } from './screens/ChequesScreen';
import { RemessasScreen } from './screens/RemessasScreen';
import { CartoriosScreen } from './screens/CartoriosScreen';
import { LancamentosScreen } from './screens/LancamentosScreen';
import { BancosScreen } from './screens/BancosScreen';
import { LADO_A_PAGAR, LADO_A_RECEBER } from './adapters/titulos';
import { OPERACOES_A_PAGAR, OPERACOES_A_RECEBER } from './screens/operacoes-de-titulo';
import { isEntity, routeFromHash, screens, type Route } from './data';

const DURACAO_DO_AVISO = 6000;

export default function App() {
  const [route, setRoute] = useState<Route>(routeFromHash);
  const [notice, setNotice] = useState('');
  const [sidebarOpen, setSidebarOpen] = useState(false);

  const headingRef = useRef<HTMLHeadingElement>(null);
  const rotaAnterior = useRef(route);

  useEffect(() => {
    const navegar = () => {
      setRoute(routeFromHash());
      setSidebarOpen(false);
    };
    window.addEventListener('hashchange', navegar);
    return () => window.removeEventListener('hashchange', navegar);
  }, []);

  useEffect(() => {
    const nome = isEntity(route)
      ? screens[route].title
      : route === 'inicio'
        ? 'Menu Principal'
        : 'Relatórios';
    document.title = `${nome} | Contas a Pagar e a Receber`;

    if (rotaAnterior.current !== route) {
      headingRef.current?.focus();
      rotaAnterior.current = route;
    }
  }, [route]);

  useEffect(() => {
    if (!notice) return;
    const relogio = window.setTimeout(() => setNotice(''), DURACAO_DO_AVISO);
    return () => window.clearTimeout(relogio);
  }, [notice]);

  const config = isEntity(route) ? screens[route] : undefined;
  const title = config?.title || (route === 'inicio' ? 'Menu Principal' : 'Relatórios');

  function telaAtual() {
    switch (route) {
      case 'inicio':
        return <Home />;
      case 'relatorios':
        return <Reports />;
      case 'clientes':
        return <PessoasScreen entity="clientes" papel="CLIENTE" onAviso={setNotice} />;
      case 'fornecedores':
        return <PessoasScreen entity="fornecedores" papel="FORNECEDOR" onAviso={setNotice} />;
      case 'pagamentos':
        return (
          <TitulosScreen
            entity="pagamentos"
            lado={LADO_A_PAGAR}
            operacoes={OPERACOES_A_PAGAR}
            onAviso={setNotice}
          />
        );
      case 'recebimentos':
        return (
          <TitulosScreen
            entity="recebimentos"
            lado={LADO_A_RECEBER}
            operacoes={OPERACOES_A_RECEBER}
            onAviso={setNotice}
          />
        );
      case 'plano':
        return <PlanoContasScreen onAviso={setNotice} />;
      case 'despesas':
        return <DespesasScreen onAviso={setNotice} />;
      case 'cheques':
        return <ChequesScreen onAviso={setNotice} />;
      case 'remessas':
        return <RemessasScreen onAviso={setNotice} />;
      case 'cartorios':
        return <CartoriosScreen onAviso={setNotice} />;
      case 'lancamentos':
        return <LancamentosScreen onAviso={setNotice} />;
      case 'bancos':
        return <BancosScreen onAviso={setNotice} />;
    }
  }

  return (
    <div className={`app-shell ${sidebarOpen ? 'sidebar-open' : ''}`}>
      <a
        className="skip-link"
        href="#main-content"
        onClick={evento => {
          evento.preventDefault();
          headingRef.current?.focus();
        }}
      >
        Ir para o conteúdo
      </a>

      <Sidebar route={route} />

      {sidebarOpen && (
        <button
          className="sidebar-backdrop"
          aria-label="Fechar menu"
          onClick={() => setSidebarOpen(false)}
        />
      )}

      <div className="main-column">
        <header className="topbar">
          <Button
            className="menu-toggle"
            aria-label="Abrir menu"
            aria-expanded={sidebarOpen}
            onClick={() => setSidebarOpen(aberto => !aberto)}
          >
            ☰
          </Button>
          <a href="#/inicio" className="screen-title">
            {title}
          </a>
          <small>Sistema de Contas a Pagar e a Receber</small>
        </header>

        <main id="main-content" className="workspace">
          <h1 ref={headingRef} tabIndex={-1}>
            {config?.heading || title}
          </h1>
          <p className="screen-description">
            {config?.description ||
              (route === 'inicio'
                ? 'Selecione uma opção para acessar o sistema.'
                : 'Visualização e impressão de relatórios do sistema.')}
          </p>

          {telaAtual()}
        </main>
      </div>

      {notice && (
        <div className="notice" role="status">
          {notice}
          <button aria-label="Dispensar mensagem" onClick={() => setNotice('')}>
            ×
          </button>
        </div>
      )}
    </div>
  );
}
