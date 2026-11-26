/**
 * Testes dos gráficos da tela de Relatórios.
 *
 * Funções puras: recebem a resposta da API e devolvem as opções do gráfico
 * e a frase de leitura, sem navegador e sem rede.
 */

import { describe, expect, it } from 'vitest';
import {
  graficoDeAtraso,
  graficoDeComposicao,
  graficoPorCategoria,
  MAXIMO_DE_CATEGORIAS,
  principaisCategorias,
  saldoPorFaixa,
} from './graficos-do-relatorio';
import type { PosicaoApi, ResumoApi, TituloVencidoApi, TotalPorCategoriaApi } from '../api/tipos';

/** Remove o espaço especial que o Intl coloca depois de "R$". */
const texto = (valor: string) => valor.replace(/\s/g, ' ');

/** Lê os dados de uma série pelo nome. */
function serie(opcoes: Record<string, unknown>, nome: string): number[] {
  const series = opcoes.series as { name: string; data: number[] }[];
  return series.find(s => s.name === nome)!.data;
}

const posicao = (parcial: Partial<PosicaoApi>): PosicaoApi => ({
  quantidadeTitulos: 1,
  valorTotal: 0,
  valorQuitado: 0,
  saldoEmAberto: 0,
  quantidadeVencidos: 0,
  valorVencido: 0,
  ...parcial,
});

const resumo = (contasAPagar: PosicaoApi, contasAReceber: PosicaoApi): ResumoApi => ({
  de: '2026-01-01',
  ate: '2026-12-31',
  contasAPagar,
  contasAReceber,
  saldoProjetado: 0,
  saldoRealizado: 0,
});

describe('gráfico de composição', () => {
  it('separa o quitado, o que ainda vai vencer e o vencido', () => {
    const grafico = graficoDeComposicao(
      resumo(
        posicao({ valorTotal: 1000, valorQuitado: 400, saldoEmAberto: 600, valorVencido: 250 }),
        posicao({ valorTotal: 2000, valorQuitado: 500, saldoEmAberto: 1500, valorVencido: 0 }),
      ),
    )!;

    const opcoes = grafico.opcoes as Record<string, unknown>;
    expect(serie(opcoes, 'Quitado')).toEqual([400, 500]);
    expect(serie(opcoes, 'Em aberto, a vencer')).toEqual([350, 1500]);
    expect(serie(opcoes, 'Vencido')).toEqual([250, 0]);
    expect(texto(grafico.leitura)).toContain('pago 40% do valor a pagar');
    expect(texto(grafico.leitura)).toContain('recebido 25% do valor a receber');
  });

  it('não desenha quando o período não tem títulos', () => {
    const vazio = posicao({ quantidadeTitulos: 0 });
    expect(graficoDeComposicao(resumo(vazio, vazio))).toBeNull();
  });
});

describe('gráfico por categoria', () => {
  const linha = (codigo: string, aPagar: number, aReceber: number): TotalPorCategoriaApi => ({
    codigo,
    descricao: `Categoria ${codigo}`,
    totalAPagar: aPagar,
    totalAReceber: aReceber,
  });

  it('mostra só categorias com movimento, da maior para a menor', () => {
    const categorias = principaisCategorias([linha('1', 10, 0), linha('2', 0, 0), linha('3', 50, 20)]);
    expect(categorias.map(c => c.codigo)).toEqual(['3', '1']);
  });

  it('junta as menores em "Outras" quando há categorias demais', () => {
    const muitas = Array.from({ length: MAXIMO_DE_CATEGORIAS + 3 }, (_, i) =>
      linha(String(i + 1), 100 - i, 0),
    );
    const categorias = principaisCategorias(muitas);

    expect(categorias).toHaveLength(MAXIMO_DE_CATEGORIAS);
    const outras = categorias.at(-1)!;
    expect(outras.descricao).toBe('Outras (4)');
    // As quatro menores: 93 + 92 + 91 + 90.
    expect(outras.totalAPagar).toBe(366);
  });

  it('aponta a maior despesa e a maior receita', () => {
    const grafico = graficoPorCategoria([linha('1', 300, 0), linha('2', 100, 800)])!;
    expect(texto(grafico.leitura)).toContain('Maior despesa: Categoria 1 (R$ 300,00, 75% do total)');
    expect(texto(grafico.leitura)).toContain('Maior receita: Categoria 2 (R$ 800,00, 100% do total)');
  });

  it('não desenha quando nenhuma categoria teve movimento', () => {
    expect(graficoPorCategoria([linha('1', 0, 0)])).toBeNull();
  });
});

describe('gráfico de atraso', () => {
  const vencido = (
    origem: TituloVencidoApi['origem'],
    diasAtraso: number,
    saldoDevedor: number,
  ): TituloVencidoApi => ({
    origem,
    numeroTitulo: `T-${diasAtraso}`,
    pessoa: 'Pessoa',
    vencimento: '2026-01-01',
    diasAtraso,
    saldoDevedor,
  });

  it('soma o saldo de cada lado por faixa de atraso, incluindo os limites', () => {
    const faixas = saldoPorFaixa([
      vencido('CONTA_A_RECEBER', 1, 10),
      vencido('CONTA_A_RECEBER', 30, 20),
      vencido('CONTA_A_RECEBER', 31, 40),
      vencido('CONTA_A_PAGAR', 90, 70),
      vencido('CONTA_A_RECEBER', 91, 100),
    ]);

    expect(faixas.aReceber).toEqual([30, 40, 0, 100]);
    expect(faixas.aPagar).toEqual([0, 0, 70, 0]);
  });

  it('destaca a parte vencida há mais de 90 dias', () => {
    const grafico = graficoDeAtraso([
      vencido('CONTA_A_RECEBER', 10, 300),
      vencido('CONTA_A_RECEBER', 120, 100),
    ])!;
    expect(texto(grafico.leitura)).toBe(
      'Do saldo vencido a receber, 25% está atrasado há mais de 90 dias (R$ 100,00).',
    );
  });

  it('diz quando nenhum saldo de um lado passa de 90 dias', () => {
    const grafico = graficoDeAtraso([vencido('CONTA_A_PAGAR', 20, 500)])!;
    expect(grafico.leitura).toBe('Nenhum saldo vencido a pagar passa de 90 dias de atraso.');
  });

  it('não desenha quando não há títulos vencidos', () => {
    expect(graficoDeAtraso([])).toBeNull();
  });
});
