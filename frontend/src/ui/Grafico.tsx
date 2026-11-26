/**
 * Área de desenho de um gráfico do Apache ECharts.
 *
 * O componente só desenha: recebe as opções prontas e não sabe nada de
 * contas a pagar ou a receber. Quem decide o que mostrar são as funções de
 * `screens/graficos-do-relatorio.ts`, que podem ser testadas sem navegador.
 *
 * Importamos só as partes usadas (gráfico de barras, eixos, legenda e dica)
 * em vez do pacote inteiro, para não carregar no navegador tipos de gráfico
 * que a aplicação não usa.
 */

import { useEffect, useRef } from 'react';
import * as echarts from 'echarts/core';
import { BarChart } from 'echarts/charts';
import { GridComponent, LegendComponent, TooltipComponent } from 'echarts/components';
import { SVGRenderer } from 'echarts/renderers';
import type { EChartsCoreOption } from 'echarts/core';

// O desenho em SVG (em vez de canvas) sai nítido na impressão do relatório.
echarts.use([BarChart, GridComponent, LegendComponent, TooltipComponent, SVGRenderer]);

type Props = {
  opcoes: EChartsCoreOption;
  /** Texto lido pelo leitor de tela no lugar do desenho. */
  descricao: string;
  altura?: number;
};

export function Grafico({ opcoes, descricao, altura = 260 }: Props) {
  const area = useRef<HTMLDivElement>(null);
  const grafico = useRef<echarts.ECharts | null>(null);

  // Cria o gráfico uma vez e acompanha o tamanho da área: a barra lateral
  // abre e fecha, e a janela muda de largura.
  useEffect(() => {
    const elemento = area.current;
    if (!elemento) return;
    const instancia = echarts.init(elemento, undefined, { renderer: 'svg' });
    grafico.current = instancia;

    const observador =
      typeof ResizeObserver === 'undefined' ? null : new ResizeObserver(() => instancia.resize());
    observador?.observe(elemento);

    return () => {
      observador?.disconnect();
      instancia.dispose();
      grafico.current = null;
    };
  }, []);

  // Troca os dados quando o período muda. O `true` substitui as opções
  // anteriores em vez de mesclar, para não sobrar categoria do período velho.
  useEffect(() => {
    grafico.current?.setOption(opcoes, true);
  }, [opcoes]);

  return (
    <div ref={area} className="grafico" role="img" aria-label={descricao} style={{ height: altura }} />
  );
}
