import type { EChartsCoreOption } from 'echarts/core';
import type { PosicaoApi, ResumoApi, TituloVencidoApi, TotalPorCategoriaApi } from '../api/tipos';
import { displayValue } from '../data';

export type GraficoMontado = {
  opcoes: EChartsCoreOption;
  leitura: string;
};

export const CORES = {
  aPagar: '#b98f59',
  aReceber: '#173652',
  quitado: '#2a597c',
  aVencer: '#9fb3c4',
  vencido: '#850d16',
};

export const MAXIMO_DE_CATEGORIAS = 8;

export const FAIXAS_DE_ATRASO = [
  { rotulo: '1 a 30 dias', ate: 30 },
  { rotulo: '31 a 60 dias', ate: 60 },
  { rotulo: '61 a 90 dias', ate: 90 },
  { rotulo: 'Mais de 90 dias', ate: Infinity },
];

const dinheiro = (valor: number) => displayValue(String(valor), 'money');

const dinheiroCurto = new Intl.NumberFormat('pt-BR', {
  style: 'currency',
  currency: 'BRL',
  notation: 'compact',
  maximumFractionDigits: 1,
});

const porcentagem = (parte: number, total: number) =>
  total > 0 ? `${Math.round((parte / total) * 100)}%` : '0%';

const centavos = (valor: number) => Math.round(valor * 100) / 100;

function base(): EChartsCoreOption {
  return {
    animation: false,
    textStyle: { fontFamily: 'Inter, Arial, sans-serif', color: '#20252a', fontSize: 12 },
    legend: { top: 0, left: 0, itemWidth: 14, itemHeight: 10, textStyle: { color: '#20252a' } },
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      valueFormatter: (valor: unknown) => dinheiro(Number(valor)),
    },
  };
}

const eixoDeValores = {
  type: 'value',
  axisLabel: { formatter: (valor: number) => dinheiroCurto.format(valor), color: '#606a73' },
  splitLine: { lineStyle: { color: '#dbdbdb' } },
};

function aVencer(posicao: PosicaoApi): number {
  return Math.max(0, centavos(posicao.saldoEmAberto - posicao.valorVencido));
}

export function graficoDeComposicao(resumo: ResumoApi): GraficoMontado | null {
  const { contasAPagar: pagar, contasAReceber: receber } = resumo;
  if (pagar.quantidadeTitulos + receber.quantidadeTitulos === 0) return null;

  const serie = (nome: string, cor: string, valores: [number, number]) => ({
    name: nome,
    type: 'bar',
    stack: 'posicao',
    barWidth: 26,
    itemStyle: { color: cor },
    data: valores,
  });

const opcoes: EChartsCoreOption = {
    ...base(),
    grid: { top: 36, left: 8, right: 40, bottom: 8, containLabel: true },
    xAxis: eixoDeValores,
    yAxis: { type: 'category', data: ['A pagar', 'A receber'], inverse: true },
    series: [
      serie('Quitado', CORES.quitado, [pagar.valorQuitado, receber.valorQuitado]),
      serie('Em aberto, a vencer', CORES.aVencer, [aVencer(pagar), aVencer(receber)]),
      serie('Vencido', CORES.vencido, [pagar.valorVencido, receber.valorVencido]),
    ],
  };

  const leitura =
    `Foi pago ${porcentagem(pagar.valorQuitado, pagar.valorTotal)} do valor a pagar ` +
    `e recebido ${porcentagem(receber.valorQuitado, receber.valorTotal)} do valor a receber. ` +
    `Estão vencidos ${dinheiro(pagar.valorVencido)} a pagar ` +
    `e ${dinheiro(receber.valorVencido)} a receber.`;

  return { opcoes, leitura };
}

export function principaisCategorias(linhas: TotalPorCategoriaApi[]): TotalPorCategoriaApi[] {
  const comMovimento = linhas
    .filter(linha => linha.totalAPagar > 0 || linha.totalAReceber > 0)
    .sort(
      (a, b) => b.totalAPagar + b.totalAReceber - (a.totalAPagar + a.totalAReceber),
    );

  if (comMovimento.length <= MAXIMO_DE_CATEGORIAS) return comMovimento;

  const principais = comMovimento.slice(0, MAXIMO_DE_CATEGORIAS - 1);
  const resto = comMovimento.slice(MAXIMO_DE_CATEGORIAS - 1);
  const outras: TotalPorCategoriaApi = {
    codigo: '',
    descricao: `Outras (${resto.length})`,
    totalAPagar: centavos(resto.reduce((total, l) => total + l.totalAPagar, 0)),
    totalAReceber: centavos(resto.reduce((total, l) => total + l.totalAReceber, 0)),
  };
  return [...principais, outras];
}

function maiorDoLado(
  linhas: TotalPorCategoriaApi[],
  campo: 'totalAPagar' | 'totalAReceber',
): string | null {
  const total = linhas.reduce((soma, linha) => soma + linha[campo], 0);
  if (total <= 0) return null;
  const maior = linhas.reduce((a, b) => (b[campo] > a[campo] ? b : a));
  return `${maior.descricao} (${dinheiro(maior[campo])}, ${porcentagem(maior[campo], total)} do total)`;
}

export function graficoPorCategoria(linhas: TotalPorCategoriaApi[]): GraficoMontado | null {
  const categorias = principaisCategorias(linhas);
  if (!categorias.length) return null;

  const rotulo = (linha: TotalPorCategoriaApi) =>
    linha.codigo ? `${linha.codigo} ${linha.descricao}` : linha.descricao;


  
const opcoes: EChartsCoreOption = {
    ...base(),
    grid: { top: 36, left: 8, right: 40, bottom: 8, containLabel: true },
    xAxis: eixoDeValores,
    yAxis: {
      type: 'category',
      inverse: true,
      data: categorias.map(rotulo),
      axisLabel: { width: 180, overflow: 'truncate' },
    },
    series: [
      { name: 'A pagar', type: 'bar', stack: 'categoria', barWidth: 18, itemStyle: { color: CORES.aPagar }, data: categorias.map(l => l.totalAPagar) },
      { name: 'A receber', type: 'bar', stack: 'categoria', barWidth: 18, itemStyle: { color: CORES.aReceber }, data: categorias.map(l => l.totalAReceber) },
    ],
  };

  const despesa = maiorDoLado(linhas, 'totalAPagar');
  const receita = maiorDoLado(linhas, 'totalAReceber');
  const frases = [
    despesa && `Maior despesa: ${despesa}.`,
    receita && `Maior receita: ${receita}.`,
  ].filter(Boolean);

  return { opcoes, leitura: frases.join(' ') };
}

export function alturaPorCategoria(quantidade: number): number {
  return Math.max(200, 60 + quantidade * 42);
}

function faixaDe(diasAtraso: number): number {
  return FAIXAS_DE_ATRASO.findIndex(faixa => diasAtraso <= faixa.ate);
}

export function saldoPorFaixa(titulos: TituloVencidoApi[]) {
  const aPagar = FAIXAS_DE_ATRASO.map(() => 0);
  const aReceber = FAIXAS_DE_ATRASO.map(() => 0);
  for (const titulo of titulos) {
    const lado = titulo.origem === 'CONTA_A_PAGAR' ? aPagar : aReceber;
    lado[faixaDe(titulo.diasAtraso)] += titulo.saldoDevedor;
  }
  return { aPagar: aPagar.map(centavos), aReceber: aReceber.map(centavos) };
}

export function graficoDeAtraso(titulos: TituloVencidoApi[]): GraficoMontado | null {
  if (!titulos.length) return null;

  const { aPagar, aReceber } = saldoPorFaixa(titulos);

  const opcoes: EChartsCoreOption = {
    ...base(),
    grid: { top: 36, left: 8, right: 16, bottom: 8, containLabel: true },
    xAxis: { type: 'category', data: FAIXAS_DE_ATRASO.map(faixa => faixa.rotulo) },
    yAxis: eixoDeValores,
    series: [
      { name: 'A pagar', type: 'bar', barMaxWidth: 36, itemStyle: { color: CORES.aPagar }, data: aPagar },
      { name: 'A receber', type: 'bar', barMaxWidth: 36, itemStyle: { color: CORES.aReceber }, data: aReceber },
    ],
  };

  const ultima = FAIXAS_DE_ATRASO.length - 1;
  const totalAReceber = aReceber.reduce((soma, v) => soma + v, 0);
  const totalAPagar = aPagar.reduce((soma, v) => soma + v, 0);
  const frases = [
    leituraDoLado('a receber', aReceber[ultima], totalAReceber),
    leituraDoLado('a pagar', aPagar[ultima], totalAPagar),
  ].filter(Boolean);

  return { opcoes, leitura: frases.join(' ') };
}

function leituraDoLado(lado: string, maisDe90: number, total: number): string | null {
  if (total <= 0) return null;
  if (maisDe90 <= 0) return `Nenhum saldo vencido ${lado} passa de 90 dias de atraso.`;
  return (
    `Do saldo vencido ${lado}, ${porcentagem(maisDe90, total)} ` +
    `está atrasado há mais de 90 dias (${dinheiro(maisDe90)}).`
  );
}
