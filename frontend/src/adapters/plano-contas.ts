import type { PlanoContaApi, PlanoContaNovo } from '../api/tipos';
import type { RecordData } from '../data';

export function montarCodigo(superior: string, complemento: string): string {
  const pai = superior.trim();
  const filho = complemento.trim();
  if (!pai) return filho;
  if (!filho) return pai;
  return `${pai}.${filho}`;
}

export function separarCodigo(codigo: string): { superior: string; complemento: string } {
  const posicao = codigo.lastIndexOf('.');
  if (posicao === -1) return { superior: '', complemento: codigo };
  return { superior: codigo.slice(0, posicao), complemento: codigo.slice(posicao + 1) };
}

export function planoContaParaRegistro(conta: PlanoContaApi): RecordData {
  const { complemento } = separarCodigo(conta.codigo);

  return {
    id: String(conta.id),
    'Nova Conta': conta.codigo,
    'Conta Superior': conta.codigoSuperior ?? '',
    'Complemento da Conta': complemento,
    'Descrição da Conta': conta.descricao,
    Consolidado: conta.consolidada ? 'Sim' : 'Não',
  };
}

export function registroParaPlanoConta(valores: Record<string, string>): PlanoContaNovo {
  const campo = (nome: string): string => (valores[nome] ?? '').trim();

  const superior = campo('Conta Superior');
  const codigo = campo('Nova Conta') || montarCodigo(superior, campo('Complemento da Conta'));

  return {
    codigo,
    descricao: campo('Descrição da Conta'),
    codigoSuperior: superior || undefined,
    consolidada: campo('Consolidado') === 'Sim',
  };
}

export function achatarArvore(
  contas: PlanoContaApi[],
  nivel = 0,
): { conta: PlanoContaApi; nivel: number }[] {
  return contas.flatMap(conta => [
    { conta, nivel },
    ...achatarArvore(conta.subcontas, nivel + 1),
  ]);
}
