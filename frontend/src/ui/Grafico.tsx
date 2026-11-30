import { useEffect, useRef } from 'react';
import * as echarts from 'echarts/core';
import { BarChart, PieChart } from 'echarts/charts';
import { GridComponent, LegendComponent, TooltipComponent } from 'echarts/components';
import { SVGRenderer } from 'echarts/renderers';
import type { EChartsCoreOption } from 'echarts/core';

echarts.use([BarChart, PieChart, GridComponent, LegendComponent, TooltipComponent, SVGRenderer]);

type Props = {
  opcoes: EChartsCoreOption;
  descricao: string;
  altura?: number;
};

export function Grafico({ opcoes, descricao, altura = 260 }: Props) {
  const area = useRef<HTMLDivElement>(null);
  const grafico = useRef<echarts.ECharts | null>(null);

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

  useEffect(() => {
    grafico.current?.setOption(opcoes, true);
  }, [opcoes]);

  return (
    <div ref={area} className="grafico" role="img" aria-label={descricao} style={{ height: altura }} />
  );
}
