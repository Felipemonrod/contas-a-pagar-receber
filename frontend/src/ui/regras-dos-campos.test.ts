/**
 * Testes das regras dos campos: máscaras, limites, validação de formato e
 * a tradução dos erros de campo da API para os rótulos da tela.
 */

import { describe, expect, it } from 'vitest';
import {
  errosDaApiPorCampo,
  errosDeFormato,
  formatar,
  mascaraCep,
  mascaraDocumento,
  mascaraTelefone,
} from './regras-dos-campos';

describe('máscaras', () => {
  it('formata CPF até 11 dígitos e passa a CNPJ a partir do 12º', () => {
    expect(mascaraDocumento('12345678901')).toBe('123.456.789-01');
    expect(mascaraDocumento('12345678000190')).toBe('12.345.678/0001-90');
    expect(mascaraDocumento('1234')).toBe('123.4');
  });

  it('descarta o que passa do CNPJ, como no CPF de 21 dígitos da tela', () => {
    expect(mascaraDocumento('123456789000000000000')).toBe('12.345.678/9000-00');
  });

  it('formata CEP e telefone fixo ou celular', () => {
    expect(mascaraCep('75690000')).toBe('75690-000');
    expect(mascaraTelefone('6434651900')).toBe('(64) 3465-1900');
    expect(mascaraTelefone('64999990000')).toBe('(64) 99999-0000');
  });

  it('não altera um valor que já está formatado', () => {
    expect(mascaraDocumento('99.999.999/0001-99')).toBe('99.999.999/0001-99');
    expect(formatar('Telefone', '(64) 3465-1900')).toBe('(64) 3465-1900');
  });

  it('corta pelo limite do banco e deixa só números onde só cabem números', () => {
    expect(formatar('Ramal', '12a345678')).toBe('123456');
    expect(formatar('Contato', 'x'.repeat(80))).toHaveLength(50);
    expect(formatar('Campo sem regra', 'livre')).toBe('livre');
  });
});

describe('validação de formato', () => {
  it('aponta cada campo incompleto pelo rótulo', () => {
    const erros = errosDeFormato(['CPF / CNPJ', 'CEP', 'Telefone', 'Internet'], {
      'CPF / CNPJ': '123.456',
      CEP: '75690-000',
      Telefone: '(64) 3465',
      Internet: 'topnet',
    });

    expect(Object.keys(erros)).toEqual(['CPF / CNPJ', 'Telefone', 'Internet']);
    expect(erros['CPF / CNPJ']).toContain('11 dígitos');
  });

  it('não reclama de campo opcional vazio', () => {
    expect(errosDeFormato(['CEP', 'Telefone'], { CEP: '', Telefone: '  ' })).toEqual({});
  });
});

describe('erros de campo da API', () => {
  it('liga o nome do campo da API ao rótulo do formulário aberto', () => {
    const { porCampo, semCampo } = errosDaApiPorCampo(
      [
        { campo: 'documento', mensagem: 'tamanho deve ser entre 0 e 18' },
        { campo: 'telefones[0].numero', mensagem: 'O numero do telefone e obrigatorio' },
        { campo: 'papeis', mensagem: 'Informe ao menos um papel' },
      ],
      ['Cliente', 'CPF / CNPJ', 'Telefone'],
    );

    expect(porCampo).toEqual({
      'CPF / CNPJ': 'tamanho deve ser entre 0 e 18',
      Telefone: 'O numero do telefone e obrigatorio',
    });
    // Sem campo na tela, a mensagem não some: vai para o aviso geral.
    expect(semCampo).toEqual(['Informe ao menos um papel']);
  });

  it('escolhe o rótulo que existe no formulário quando o nome se repete', () => {
    const erro = [{ campo: 'valor', mensagem: 'deve ser positivo' }];
    expect(errosDaApiPorCampo(erro, ['Valor do Título']).porCampo).toEqual({
      'Valor do Título': 'deve ser positivo',
    });
    expect(errosDaApiPorCampo(erro, ['Valor']).porCampo).toEqual({ Valor: 'deve ser positivo' });
  });
});
