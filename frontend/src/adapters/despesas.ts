import type { DespesaApi, DespesaNova, PlanoContaItemApi } from '../api/tipos';
import type { RecordData } from '../data';

export function despesaParaRegistro(despesa: DespesaApi): RecordData {
  return {
    id: String(despesa.id),
    Número: String(despesa.id),
    Lançamento: despesa.categoria,
    'Data Lanç.': despesa.dataLancamento,
    'Previsão de Pagamento': despesa.previsaoPagamento,
    'Valor Previsto': String(despesa.valorPrevisto),
    Descrição: despesa.descricao,
    Situação: despesa.realizada ? 'REALIZADA' : 'PREVISTA',
    'Número do Título': despesa.numeroTitulo ?? '',
  };
}

export function registroParaDespesa(
  valores: Record<string, string>,
  planoContaId: number,
): DespesaNova {
  const campo = (nome: string): string => (valores[nome] ?? '').trim();

  return {
    planoContaId,
    descricao: campo('Descrição'),
    valorPrevisto: Number(campo('Valor Previsto')) || 0,
    previsaoPagamento: campo('Previsão de Pagamento'),
  };
}

export function rotuloDaCategoria(conta: PlanoContaItemApi): string {
  return `${conta.codigo} - ${conta.descricao}`;
}

export function acharCategoriaPorRotulo(
  rotulo: string,
  categorias: PlanoContaItemApi[],
): PlanoContaItemApi | undefined {
  const procurado = rotulo.trim();
  return categorias.find(conta => rotuloDaCategoria(conta) === procurado);
}
