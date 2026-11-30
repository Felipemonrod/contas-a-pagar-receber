import {
  useEffect,
  useId,
  useRef,
  type ButtonHTMLAttributes,
  type CSSProperties,
  type ReactNode,
} from 'react';
import assets from './assets.json';
import { displayValue, groups, type Column, type RecordData, type Route } from './data';

export function Button({
  children,
  primary = false,
  className = '',
  ...props
}: ButtonHTMLAttributes<HTMLButtonElement> & { primary?: boolean }) {
  return (
    <button {...props} className={`delphi-button ${primary ? 'primary' : ''} ${className}`}>
      <span>{children}</span>
    </button>
  );
}

export function Sidebar({ route }: { route: Route }) {
  const design = assets.screens[route];

  return (
    <aside className="sidebar">
      <a
        className="brand"
        href="#/inicio"
        aria-label="Contas a Pagar e a Receber — Menu Principal"
      >
        <strong>
          Contas a Pagar
          <br />e a Receber
        </strong>
        <small>Sistema financeiro</small>
      </a>

      <nav aria-label="Menu principal" className="folders">
        {groups.map((group, index) => (
          <section className="root-folder" key={group.title} aria-labelledby={`folder-${index}`}>
            <img
              className="root-folder-art"
              src={`/assets/${design.roots[index].asset}`}
              alt=""
              aria-hidden="true"
            />

            <h2 id={`folder-${index}`} className="folder-title">
              {index === 1 ? <a href="#/plano">{group.title}</a> : group.title}
            </h2>

            {group.items.map(([key, label]) => {
              const imagem = `/assets/${design.menu[label as keyof typeof design.menu]}`;
              return (
                <a
                  key={key}
                  href={`#/${key}`}
                  aria-current={route === key ? 'page' : undefined}
                  className="folder-link"
                  style={{ '--tab-image': `url("${imagem}")` } as CSSProperties}
                >
                  <img src={imagem} alt="" aria-hidden="true" />
                  <span>{label}</span>
                </a>
              );
            })}
          </section>
        ))}
      </nav>
    </aside>
  );
}

const LARGURA_PADRAO = 150;

export function DataTable({
  label,
  columns,
  rows,
  selectedId,
  onSelect,
  onEdit,
}: {
  label: string;
  columns: Column[];
  rows: RecordData[];
  selectedId?: string;
  onSelect: (id: string) => void;
  onEdit?: (id: string) => void;
}) {
  const total = columns.reduce((soma, coluna) => soma + (coluna.width || LARGURA_PADRAO), 0);

  const descrever = (row: RecordData, coluna: Column) =>
    row[columns[1]?.key] || row[coluna.key] || 'registro';

  return (
    <div className="table-scroll">
      <table aria-label={label} style={{ width: total }}>
        <colgroup>
          {columns.map(coluna => (
            <col
              key={coluna.key}
              style={{ width: `${((coluna.width || LARGURA_PADRAO) / total) * 100}%` }}
            />
          ))}
        </colgroup>

        <thead>
          <tr>
            {columns.map(coluna => (
              <th scope="col" key={coluna.key}>
                {coluna.label}
              </th>
            ))}
          </tr>
        </thead>

        <tbody>
          {!rows.length && (
            <tr>
              <td colSpan={columns.length} className="empty-state">
                Nenhum registro encontrado.
              </td>
            </tr>
          )}

          {rows.map(row => (
            <tr
              key={row.id}
              className={row.id === selectedId ? 'selected-row' : ''}
              aria-selected={row.id === selectedId}
            >
              {columns.map((coluna, indice) => (
                <td key={coluna.key}>
                  {indice === 0 ? (
                    <button
                      className="row-select"
                      type="button"
                      aria-label={`Selecionar ${descrever(row, coluna)}`}
                      onClick={() => onSelect(row.id)}
                      onDoubleClick={() => onEdit?.(row.id)}
                    >
                      {displayValue(row[coluna.key], coluna.format)}
                    </button>
                  ) : (
                    <span onClick={() => onSelect(row.id)} onDoubleClick={() => onEdit?.(row.id)}>
                      {displayValue(row[coluna.key], coluna.format)}
                    </span>
                  )}
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

export function Modal({
  title,
  onClose,
  children,
  compact = false,
}: {
  title: string;
  onClose: () => void;
  children: ReactNode;
  compact?: boolean;
}) {
  const referencia = useRef<HTMLDialogElement>(null);
  const idDoTitulo = useId();

  useEffect(() => {
    const dialog = referencia.current!;
    const focoAnterior = document.activeElement as HTMLElement | null;

    dialog.showModal();
    dialog.querySelector<HTMLElement>('input:not([type="checkbox"]), select, textarea')?.focus();

    return () => {
      if (dialog.open) dialog.close();
      focoAnterior?.focus();
    };
  }, []);

  return (
    <dialog
      ref={referencia}
      className={`modal ${compact ? 'compact' : ''}`}
      aria-labelledby={idDoTitulo}
      onCancel={evento => {
        evento.preventDefault();
        onClose();
      }}
      onClick={evento => {
        if (evento.target === evento.currentTarget) onClose();
      }}
    >
      <header className="modal-titlebar">
        <h2 id={idDoTitulo}>{title}</h2>
        <Button className="close-button" aria-label="Fechar janela" onClick={onClose}>
          ×
        </Button>
      </header>
      {children}
    </dialog>
  );
}
