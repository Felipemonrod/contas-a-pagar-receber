import { useEffect, useRef, useState } from 'react';
import { mensagemDoErro } from '../api/http';

export type Recurso<T> = {
  dados: T | null;
  carregando: boolean;
  erro: string;
  recarregar: () => void;
};

export function useRecurso<T>(buscar: () => Promise<T>, chave: string): Recurso<T> {
  const [dados, setDados] = useState<T | null>(null);
  const [carregando, setCarregando] = useState(true);
  const [erro, setErro] = useState('');
  const [tentativa, setTentativa] = useState(0);

  const buscarAtual = useRef(buscar);
  buscarAtual.current = buscar;

  useEffect(() => {
    let cancelado = false;

    setCarregando(true);
    setErro('');

    buscarAtual
      .current()
      .then(resultado => {
        if (!cancelado) setDados(resultado);
      })
      .catch((problema: unknown) => {
        if (!cancelado) setErro(mensagemDoErro(problema));
      })
      .finally(() => {
        if (!cancelado) setCarregando(false);
      });

    return () => {
      cancelado = true;
    };
  }, [chave, tentativa]);

  return {
    dados,
    carregando,
    erro,
    recarregar: () => setTentativa(numero => numero + 1),
  };
}
