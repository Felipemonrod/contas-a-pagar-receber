/**
 * Gráficos da tela de Relatórios.
 *
 * Cada gráfico responde a uma pergunta de quem administra o caixa:
 *
 *   composição    Quanto do que foi lançado já foi quitado, quanto ainda
 *                 vai vencer e quanto já está atrasado?
 *   categorias    Em quais categorias do plano de contas está o dinheiro
 *                 que sai e o que entra?
 *   atraso        Há quanto tempo os títulos vencidos estão em aberto?
 *                 (análise de envelhecimento, ou "aging", usada em cobrança:
 *                 quanto mais velho o atraso, menor a chance de receber)
 *
 * Os números vêm prontos de /api/relatorios. Aqui só se reorganizam os
 * valores para o desenho; nenhuma regra financeira é recalculada.
 *
 * Cada função devolve as opções do ECharts e uma "leitura": uma frase com a
 * conclusão principal, para o gráfico não ficar só como enfeite. Quando não
 * há o que desenhar, devolve `null` e a tela mostra o aviso de vazio.
 */

import type { EChartsCoreOption } from 'echarts/core';
import type { PosicaoApi, ResumoApi, TituloVencidoApi, TotalPorCategoriaApi } from '../api/tipos';
import { displayValue } from '../data';

export type GraficoMontado = {
  opcoes: EChartsCoreOption;
  leitura: string;
};

/**
 * Cores tiradas da paleta que a aplicação já usa (styles.css): o azul da
 * barra lateral, o ocre das pastas e o vermelho dos valores vencidos.
 */
export const CORES = {
  aPagar: '#b98f59',
  aReceber: '#173652',
  quitado: '#2a597c',
  aVencer: '#9fb3c4',
  vencido: '#850d16',
};

/** Quantas categorias aparecem por nome; o resto é somado em "Outras". */
export const MAXIMO_DE_CATEGORIAS = 8;

/** Faixas de atraso da análise de envelhecimento, em dias. */
export const FAIXAS_DE_ATRASO = [
  { rotulo: '1 a 30 dias', ate: 30 },
  { rotulo: '31 a 60 dias', ate: 60 },
  { rotulo: '61 a 90 dias', ate: 90 },
  { rotulo: 'Mais de 90 dias', ate: Infinity },
];

const dinheiro = (valor: number) => displayValue(String(valor), 'money');

/** Valor curto para o eixo: "R$ 12 mil" em vez de "R$ 12.000,00". */
const dinheiroCurto = new Intl.NumberFormat('pt-BR', {
  style: 'currency',
  currency: 'BRL',
  notation: 'compact',
  maximumFractionDigits: 1,
});

const porcentagem = (parte: number, total: number) =>
  total > 0 ? `${Math.round((parte / total) * 100)}%` : '0%';

/** Arredonda para centavos, evitando sobras como 0,30000000000000004. */
const centavos = (valor: number) => Math.round(valor * 100) / 100;

/**
 * Opções comuns aos três gráficos: fonte e cores do texto iguais às da
 * aplicação, dica em reais e sem animação (o relatório também é impresso,
 * e uma animação em andamento sairia pela metade no papel).
 */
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

// ---------------------------------------------------------------------------
// Composição: quitado, a vencer e vencido
// ---------------------------------------------------------------------------

/** O que ainda está em aberto e não venceu. Nunca negativo. */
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

// ---------------------------------------------------------------------------
// Pagar e receber por categoria
// ---------------------------------------------------------------------------

/**
 * Deixa só as categorias com movimento, da maior para a menor, e junta as
 * menores em "Outras" para o gráfico continuar legível.
 */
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

/** A categoria de maior valor em um dos lados, com sua fatia do total. */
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
    // Empilhadas: quase toda categoria é só de despesa ou só de receita, e
    // lado a lado sobraria um espaço vazio no lugar da barra de valor zero.
    series: [
      { name: 'A pagar', type: 'bar', stack: 'categoria', barWidth: 18, itemStyle: { color: CORES.aPagar }, data: categorias.map(l => l.totalAPagar) },
      { name: 'A receber', type: 'bar', stack: 'categoria', barWidth: 18, itemStyle: { color: CORES.aReceber }, data: categorias.map(l => l.totalAReceber) },
    ],
  };

  // A leitura usa todas as linhas, não só as que couberam no gráfico.
  const despesa = maiorDoLado(linhas, 'totalAPagar');
  const receita = maiorDoLado(linhas, 'totalAReceber');
  const frases = [
    despesa && `Maior despesa: ${despesa}.`,
    receita && `Maior receita: ${receita}.`,
  ].filter(Boolean);

  return { opcoes, leitura: frases.join(' ') };
}

/** Altura que dá espaço para cada categoria, sem espremer as barras. */
export function alturaPorCategoria(quantidade: number): number {
  return Math.max(200, 60 + quantidade * 42);
}

// ---------------------------------------------------------------------------
// Envelhecimento da inadimplência
// ---------------------------------------------------------------------------

/** Índice da faixa de atraso em que o título cai. */
function faixaDe(diasAtraso: number): number {
  return FAIXAS_DE_ATRASO.findIndex(faixa => diasAtraso <= faixa.ate);
}

/** Soma o saldo devedor de cada lado do caixa por faixa de atraso. */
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

  // A última faixa é a de recuperação mais difícil; é ela que a leitura destaca.
  const ultima = FAIXAS_DE_ATRASO.length - 1;
  const totalAReceber = aReceber.reduce((soma, v) => soma + v, 0);
  const totalAPagar = aPagar.reduce((soma, v) => soma + v, 0);
  const frases = [
    leituraDoLado('a receber', aReceber[ultima], totalAReceber),
    leituraDoLado('a pagar', aPagar[ultima], totalAPagar),
  ].filter(Boolean);

  return { opcoes, leitura: frases.join(' ') };
}

/** Frase sobre a parte de um lado vencida há mais de 90 dias. */
function leituraDoLado(lado: string, maisDe90: number, total: number): string | null {
  if (total <= 0) return null;
  if (maisDe90 <= 0) return `Nenhum saldo vencido ${lado} passa de 90 dias de atraso.`;
  return (
    `Do saldo vencido ${lado}, ${porcentagem(maisDe90, total)} ` +
    `está atrasado há mais de 90 dias (${dinheiro(maisDe90)}).`
  );
}
