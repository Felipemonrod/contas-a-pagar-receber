// =====================================================================
// Popula o sistema com dados de exemplo para a apresentacao.
//
// Tudo e cadastrado PELA API (api-gateway, porta 9500), e nao direto no
// banco: assim as regras de negocio valem para os dados de exemplo tambem.
//
// Uso (com os microsservicos no ar):
//     node popular-dados.mjs
//
// Pode rodar mais de uma vez: o que ja existe (mesmo documento, mesmo
// numero de titulo, mesmo codigo) e pulado.
//
// As datas sao relativas a HOJE, para que existam titulos vencidos em
// todas as faixas do grafico de atraso (1-30, 31-60, 61-90, +90 dias).
// =====================================================================

const API = process.env.API_URL ?? 'http://localhost:9500/api';

// Os endpoints de insercao aceitam 20 requisicoes a cada 10 s (Resilience4j).
// Uma pausa curta entre as chamadas evita bater nesse limite.
const PAUSA_MS = 550;
const esperar = ms => new Promise(r => setTimeout(r, ms));

async function chamar(metodo, caminho, corpo) {
  await esperar(PAUSA_MS);
  const resposta = await fetch(API + caminho, {
    method: metodo,
    headers: corpo ? { 'Content-Type': 'application/json' } : {},
    body: corpo ? JSON.stringify(corpo) : undefined,
  });
  const texto = await resposta.text();
  let json = null;
  try {
    json = texto ? JSON.parse(texto) : null;
  } catch {
    json = texto; // alguns endpoints (ex.: atualizar-vencidas) respondem texto
  }
  if (!resposta.ok) {
    const erro = new Error(`${metodo} ${caminho} -> ${resposta.status}: ${json?.mensagem ?? texto}`);
    erro.status = resposta.status;
    throw erro;
  }
  return json;
}
const get = c => chamar('GET', c);
const post = (c, b) => chamar('POST', c, b);

// ---------------------------------------------------------------------
// Datas relativas a hoje
// ---------------------------------------------------------------------
const hoje = new Date();
function dia(deslocamento) {
  const d = new Date(hoje);
  d.setDate(d.getDate() + deslocamento);
  return d.toISOString().slice(0, 10);
}

// ---------------------------------------------------------------------
// CNPJ e CPF com digitos verificadores validos
// ---------------------------------------------------------------------
function digito(numeros, pesos) {
  const soma = numeros.reduce((t, n, i) => t + n * pesos[i], 0);
  const resto = soma % 11;
  return resto < 2 ? 0 : 11 - resto;
}
function cnpj(base8) {
  const n = [...(base8 + '0001')].map(Number);
  n.push(digito(n, [5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2]));
  n.push(digito(n, [6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2]));
  const s = n.join('');
  return `${s.slice(0, 2)}.${s.slice(2, 5)}.${s.slice(5, 8)}/${s.slice(8, 12)}-${s.slice(12)}`;
}
function cpf(base9) {
  const n = [...base9].map(Number);
  n.push(digito(n, [10, 9, 8, 7, 6, 5, 4, 3, 2]));
  n.push(digito(n, [11, 10, 9, 8, 7, 6, 5, 4, 3, 2]));
  const s = n.join('');
  return `${s.slice(0, 3)}.${s.slice(3, 6)}.${s.slice(6, 9)}-${s.slice(9)}`;
}

// ---------------------------------------------------------------------
// Contadores para o resumo final
// ---------------------------------------------------------------------
const resumo = { criados: 0, pulados: 0, falhas: [] };
async function tentar(descricao, fn) {
  try {
    const r = await fn();
    resumo.criados++;
    return r;
  } catch (e) {
    if (e.status === 409 || e.status === 422) {
      resumo.pulados++;
      return null;
    }
    resumo.falhas.push(`${descricao}: ${e.message}`);
    return null;
  }
}

// =====================================================================
// 1. Plano de contas: categorias extras, para o grafico por categoria
//    ter variedade (e mostrar o agrupamento em "Outras").
// =====================================================================
async function popularPlanoDeContas() {
  console.log('Plano de contas...');
  const novas = [
    { codigo: '11.04', descricao: 'Vendas de Mercadorias', codigoSuperior: '11', consolidada: false },
    { codigo: '11.05', descricao: 'Prestacao de Servicos', codigoSuperior: '11', consolidada: false },
    { codigo: '21.07', descricao: 'Aluguel', codigoSuperior: '21', consolidada: false },
    { codigo: '21.08', descricao: 'Material de Escritorio', codigoSuperior: '21', consolidada: false },
  ];
  const existentes = new Set((await get('/plano-contas')).map(c => c.codigo));
  for (const c of novas) {
    if (existentes.has(c.codigo)) { resumo.pulados++; continue; }
    await tentar(`categoria ${c.codigo}`, () => post('/plano-contas', c));
  }
  const analiticas = await get('/plano-contas/analiticas');
  return Object.fromEntries(analiticas.map(c => [c.codigo, c.id]));
}

// =====================================================================
// 2. Pessoas: fornecedores e clientes
// =====================================================================
const PESSOAS = [
  // Fornecedores
  { chave: 'celg', nome: 'Equatorial Energia Goias', documento: cnpj('01543032'), papeis: ['FORNECEDOR'],
    email: 'atendimento@equatorial.example', condicaoPagamento: '30', vendedor: 'Central',
    telefones: [{ numero: '(62) 3243-2000', tipo: 'COMERCIAL' }],
    enderecos: [{ logradouro: 'Rua 2', numero: '505', bairro: 'Setor Central', cep: '74013-020', cidade: 'Goiania', uf: 'GO', principal: true }] },
  { chave: 'saneago', nome: 'Saneago Saneamento de Goias', documento: cnpj('01616929'), papeis: ['FORNECEDOR'],
    condicaoPagamento: '30',
    telefones: [{ numero: '(62) 3243-3100', tipo: 'COMERCIAL' }],
    enderecos: [{ logradouro: 'Av. Fued Jose Sebba', numero: '1245', cep: '74805-100', cidade: 'Goiania', uf: 'GO', principal: true }] },
  { chave: 'telecom', nome: 'Conecta Telecom Ltda', documento: cnpj('10345678'), papeis: ['FORNECEDOR'],
    condicaoPagamento: '15', descontoNegociado: '2%', prazoEntregaDias: 5, vendedor: 'Marcos',
    telefones: [{ numero: '(64) 3431-1020', tipo: 'COMERCIAL' }],
    enderecos: [{ logradouro: 'Rua Goias', numero: '120', cep: '75830-000', cidade: 'Mineiros', uf: 'GO', principal: true }] },
  { chave: 'papelaria', nome: 'Papelaria Central Ltda', documento: cnpj('20456789'), papeis: ['FORNECEDOR'],
    condicaoPagamento: '28', descontoNegociado: '5%', prazoEntregaDias: 3, vendedor: 'Juliana',
    email: 'vendas@papelariacentral.example',
    telefones: [{ numero: '(64) 3661-2233', tipo: 'COMERCIAL' }],
    enderecos: [{ logradouro: 'Av. Ino Rezende', numero: '880', cep: '75830-000', cidade: 'Mineiros', uf: 'GO', principal: true }] },
  { chave: 'imobiliaria', nome: 'Imobiliaria Horizonte S/A', documento: cnpj('30567890'), papeis: ['FORNECEDOR'],
    condicaoPagamento: '10',
    telefones: [{ numero: '(64) 3661-4400', tipo: 'COMERCIAL' }],
    enderecos: [{ logradouro: 'Rua 12', numero: '45', cidade: 'Mineiros', uf: 'GO', principal: true }] },
  { chave: 'distribuidora', nome: 'Distribuidora Cerrado Ltda', documento: cnpj('40678901'), papeis: ['FORNECEDOR', 'CLIENTE'],
    condicaoPagamento: '30/60', descontoNegociado: '3%', prazoEntregaDias: 7, vendedor: 'Ricardo', contato: 'Ricardo',
    telefones: [{ numero: '(62) 3212-9090', tipo: 'COMERCIAL' }],
    enderecos: [{ logradouro: 'Rodovia GO-060', numero: '3000', cidade: 'Goiania', uf: 'GO', principal: true }] },

  // Clientes
  // Greensoft tem COMERCIAL + FAX: e o caso do "defeito mais instrutivo"
  // (slide 11). Editar o nome pela tela tem de manter o FAX.
  { chave: 'greensoft', nome: 'Greensoft Sistemas Ltda', documento: cnpj('50789012'), papeis: ['CLIENTE'],
    inscricaoEstadual: '10.123.456-7', email: 'financeiro@greensoft.example', contato: 'Erica',
    telefones: [
      { numero: '(11) 4022-1000', ramal: '21', tipo: 'COMERCIAL' },
      { numero: '(11) 4022-1001', tipo: 'FAX' },
    ],
    enderecos: [{ logradouro: 'Rua Jarinu', numero: '594', bairro: 'Tatuape', cep: '03306-000', cidade: 'Sao Paulo', uf: 'SP', principal: true }] },
  { chave: 'agro', nome: 'Agropecuaria Boa Safra Ltda', documento: cnpj('60890123'), papeis: ['CLIENTE'],
    contato: 'Sr. Antonio', email: 'compras@boasafra.example',
    telefones: [{ numero: '(64) 3661-7788', tipo: 'COMERCIAL' }],
    enderecos: [{ logradouro: 'Fazenda Boa Safra', cidade: 'Mineiros', uf: 'GO', principal: true }] },
  { chave: 'escola', nome: 'Colegio Saber Mais', documento: cnpj('70901234'), papeis: ['CLIENTE'],
    contato: 'Patricia',
    telefones: [{ numero: '(64) 3661-5050', tipo: 'COMERCIAL' }],
    enderecos: [{ logradouro: 'Rua 5', numero: '200', cep: '75830-000', cidade: 'Mineiros', uf: 'GO', principal: true }] },
  { chave: 'mercado', nome: 'Supermercado Bom Preco', documento: cnpj('81012345'), papeis: ['CLIENTE'],
    contato: 'Fernando',
    telefones: [{ numero: '(64) 3661-9000', tipo: 'COMERCIAL' }],
    enderecos: [{ logradouro: 'Av. Antonio Carlos Paniago', numero: '1500', cidade: 'Mineiros', uf: 'GO', principal: true }] },
  { chave: 'ana', nome: 'Ana Paula Ferreira', documento: cpf('123456789'), papeis: ['CLIENTE'],
    email: 'ana.ferreira@email.example',
    telefones: [{ numero: '(64) 99912-3456', tipo: 'CELULAR' }],
    enderecos: [{ logradouro: 'Rua das Flores', numero: '77', cep: '75830-000', cidade: 'Mineiros', uf: 'GO', principal: true }] },
  { chave: 'clinica', nome: 'Clinica Vida e Saude', documento: cnpj('91123456'), papeis: ['CLIENTE'],
    contato: 'Dr. Paulo',
    telefones: [{ numero: '(64) 3661-3030', tipo: 'COMERCIAL' }],
    enderecos: [{ logradouro: 'Rua 8', numero: '310', cidade: 'Mineiros', uf: 'GO', principal: true }] },
];

async function popularPessoas() {
  console.log('Pessoas...');
  const porDocumento = new Map();
  for (const papel of ['CLIENTE', 'FORNECEDOR']) {
    for (const p of await get(`/pessoas?papel=${papel}`)) porDocumento.set(p.documento, p.id);
  }
  const ids = {};
  for (const { chave, ...pessoa } of PESSOAS) {
    if (porDocumento.has(pessoa.documento)) {
      ids[chave] = porDocumento.get(pessoa.documento);
      resumo.pulados++;
      continue;
    }
    const criada = await tentar(`pessoa ${pessoa.nome}`, () => post('/pessoas', pessoa));
    if (criada) ids[chave] = criada.id;
  }
  return ids;
}

// =====================================================================
// 3. Titulos a pagar e a receber
//    venc/emis = dias a partir de hoje (negativo = passado)
//    pagar     = fracao ja quitada (1 = PAGA, 0.4 = PARCIAL)
// =====================================================================
const A_PAGAR = [
  { num: 'CP-1001', pessoa: 'celg', cat: '21.03', valor: 1850.4, emis: -160, venc: -130, pagar: 1, obs: 'Energia - junho' },
  { num: 'CP-1002', pessoa: 'celg', cat: '21.03', valor: 1920.75, emis: -70, venc: -40, pagar: 1, obs: 'Energia - setembro' },
  { num: 'CP-1003', pessoa: 'celg', cat: '21.03', valor: 2010.1, emis: -20, venc: 10, obs: 'Energia - novembro' },
  { num: 'CP-1004', pessoa: 'saneago', cat: '21.04', valor: 420.3, emis: -95, venc: -75, obs: 'Agua - agosto' },
  { num: 'CP-1005', pessoa: 'saneago', cat: '21.04', valor: 455.9, emis: -10, venc: 15, obs: 'Agua - novembro' },
  { num: 'CP-1006', pessoa: 'telecom', cat: '21.05', valor: 389.9, emis: -50, venc: -20, acrescimoDia: 1.5, obs: 'Internet e telefonia' },
  { num: 'CP-1007', pessoa: 'imobiliaria', cat: '21.07', valor: 4500, emis: -120, venc: -110, pagar: 1, obs: 'Aluguel - agosto' },
  { num: 'CP-1008', pessoa: 'imobiliaria', cat: '21.07', valor: 4500, emis: -30, venc: -5, acrescimoDia: 15, obs: 'Aluguel - novembro' },
  { num: 'CP-1009', pessoa: 'imobiliaria', cat: '21.07', valor: 4500, emis: -1, venc: 25, desconto: 225, validadeDesconto: 20, obs: 'Aluguel - dezembro' },
  { num: 'CP-1010', pessoa: 'papelaria', cat: '21.08', valor: 780.5, emis: -45, venc: -15, pagar: 0.5, obs: 'Material de escritorio' },
  { num: 'CP-1011', pessoa: 'distribuidora', cat: '21.02', valor: 12600, emis: -150, venc: -120, obs: 'Duplicata - mercadorias' },
  { num: 'CP-1012', pessoa: 'distribuidora', cat: '21.01', valor: 8350, emis: -40, venc: 20, obs: 'Compra de estoque' },
  { num: 'CP-1013', pessoa: 'telecom', cat: '21.06', valor: 650, emis: -60, venc: -50, pagar: 1, obs: 'Condominio da sala comercial' },
];

const A_RECEBER = [
  { num: 'CR-2001', pessoa: 'greensoft', cat: '11.05', valor: 9800, emis: -150, venc: -120, pagar: 1, obs: 'Consultoria - julho' },
  { num: 'CR-2002', pessoa: 'greensoft', cat: '11.05', valor: 9800, emis: -60, venc: -30, pagar: 0.4, obs: 'Consultoria - outubro' },
  { num: 'CR-2003', pessoa: 'greensoft', cat: '11.05', valor: 9800, emis: -5, venc: 25, obs: 'Consultoria - dezembro' },
  { num: 'CR-2004', pessoa: 'agro', cat: '11.04', valor: 15400, emis: -170, venc: -140, acrescimoDia: 12, obs: 'Venda de insumos' },
  { num: 'CR-2005', pessoa: 'agro', cat: '11.04', valor: 7200, emis: -20, venc: 40, obs: 'Venda de insumos' },
  { num: 'CR-2006', pessoa: 'escola', cat: '11.05', valor: 3200, emis: -100, venc: -70, obs: 'Manutencao de sistemas' },
  { num: 'CR-2007', pessoa: 'escola', cat: '11.05', valor: 3200, emis: -40, venc: -10, acrescimoDia: 4, obs: 'Manutencao de sistemas' },
  { num: 'CR-2008', pessoa: 'mercado', cat: '11.04', valor: 5600, emis: -80, venc: -50, pagar: 1, obs: 'Venda de equipamentos' },
  { num: 'CR-2009', pessoa: 'mercado', cat: '11.04', valor: 4350, emis: -45, venc: -45, obs: 'Venda de equipamentos' },
  { num: 'CR-2010', pessoa: 'ana', cat: '11.03', valor: 850, emis: -30, venc: 0, pagar: 1, obs: 'Servico avulso' },
  { num: 'CR-2011', pessoa: 'clinica', cat: '11.05', valor: 6100, emis: -15, venc: 15, desconto: 300, validadeDesconto: 10, obs: 'Implantacao de sistema' },
  { num: 'CR-2012', pessoa: 'distribuidora', cat: '11.04', valor: 2780, emis: -200, venc: -100, obs: 'Venda de mercadorias' },
];

async function popularTitulos(lado, titulos, ids, cats) {
  const pagar = lado === 'pagar';
  const base = pagar ? '/contas-pagar' : '/contas-receber';
  console.log(pagar ? 'Contas a pagar...' : 'Contas a receber...');

  const existentes = new Map((await get(base)).map(t => [t.numeroTitulo, t.id]));
  const criados = {};
  for (const t of titulos) {
    if (existentes.has(t.num)) { criados[t.num] = existentes.get(t.num); resumo.pulados++; continue; }
    const corpo = {
      numeroTitulo: t.num,
      pessoaId: ids[t.pessoa],
      tipoTitulo: 'DUPLICATA',
      valor: t.valor,
      emissao: dia(t.emis),
      vencimento: dia(t.venc),
      desconto: t.desconto,
      validadeDesconto: t.validadeDesconto !== undefined ? dia(t.validadeDesconto) : undefined,
      acrescimoDia: t.acrescimoDia,
      observacao: t.obs,
      rateios: [{ planoContaId: cats[t.cat], valor: t.valor }],
    };
    const criado = await tentar(`titulo ${t.num}`, () => post(base, corpo));
    if (!criado) continue;
    criados[t.num] = criado.id;

    if (t.pagar) {
      // Quitado alguns dias depois do vencimento (ou hoje, se ainda nao chegou).
      const quando = dia(Math.min(t.venc + 3, 0));
      const valor = Math.round(t.valor * t.pagar * 100) / 100;
      const quitacao = pagar
        ? { dataPagamento: quando, formaPagamento: 'PIX', valorPago: t.pagar === 1 ? undefined : valor }
        : { dataRecebimento: quando, formaPagamento: 'BOLETO', valorRecebido: t.pagar === 1 ? undefined : valor };
      await tentar(`quitacao ${t.num}`, () =>
        post(`${base}/${criado.id}/${pagar ? 'pagamento' : 'recebimento'}`, quitacao),
      );
    }
  }
  // Marca como VENCIDA o que esta em aberto e ja passou do vencimento.
  await tentar(`atualizar vencidas (${lado})`, () => post(`${base}/atualizar-vencidas`));
  return criados;
}

// =====================================================================
// 4. Cadastros de apoio: bancos, cartorios, cheques, despesas e remessa
// =====================================================================
async function popularApoio(ids, cats, receber) {
  console.log('Bancos, cartorios, cheques, despesas...');

  // Bancos -> agencia -> conta corrente
  const bancos = await get('/bancos');
  const contas = [];
  for (const b of [
    { codigo: '001', nome: 'Banco do Brasil', agencia: { numero: '1234-5', nome: 'Mineiros Centro', gerente: 'Carlos' }, conta: '45678-9' },
    { codigo: '104', nome: 'Caixa Economica Federal', agencia: { numero: '0987', nome: 'Mineiros', gerente: 'Luciana' }, conta: '00012345-6' },
    { codigo: '756', nome: 'Sicoob', agencia: { numero: '3001', nome: 'Sicoob Credisul' }, conta: '98765-4' },
  ]) {
    if (bancos.some(x => x.codigo === b.codigo)) { resumo.pulados++; continue; }
    const banco = await tentar(`banco ${b.codigo}`, () => post('/bancos', { codigo: b.codigo, nome: b.nome }));
    if (!banco) continue;
    const ag = await tentar(`agencia ${b.agencia.numero}`, () =>
      post('/agencias', { bancoId: banco.id, ...b.agencia, endereco: 'Mineiros - GO', telefone: '(64) 3661-0000' }));
    if (!ag) continue;
    const cc = await tentar(`conta ${b.conta}`, () =>
      post('/contas-correntes', { agenciaId: ag.id, numero: b.conta, tipo: 'CORRENTE', limite: 5000 }));
    if (cc) contas.push(cc.id);
  }

  // Cartorios
  const cartorios = await get('/cartorios');
  let cartorioId = cartorios[0]?.id;
  for (const c of [
    { nome: '1o Tabelionato de Protesto', contato: 'Marta', telefone: '(64) 3661-1111' },
    { nome: 'Cartorio de Registro Civil', contato: 'Joao', telefone: '(64) 3661-2222' },
  ]) {
    if (cartorios.some(x => x.nome === c.nome)) { resumo.pulados++; continue; }
    const criado = await tentar(`cartorio ${c.nome}`, () => post('/cartorios', c));
    cartorioId ??= criado?.id;
  }

  // Cheques pre-datados (precisam de conta corrente)
  if (contas.length) {
    const cheques = [
      { numeroCheque: '000101', pessoaId: ids.mercado, emissao: dia(-10), deposito: dia(5), valor: 1200 },
      { numeroCheque: '000102', pessoaId: ids.mercado, emissao: dia(-10), deposito: dia(35), valor: 1200 },
      { numeroCheque: '850020', pessoaId: ids.ana, emissao: dia(-3), deposito: dia(20), valor: 425 },
      { numeroCheque: '330777', pessoaId: ids.clinica, emissao: dia(-25), deposito: dia(-2), valor: 2300 },
    ];
    for (const [i, ch] of cheques.entries()) {
      await tentar(`cheque ${ch.numeroCheque}`, () => post('/cheques', { ...ch, contaCorrenteId: contas[i % contas.length] }));
    }
  }

  // Despesas previstas (RN03: viram titulo quando a fatura chega)
  const despesas = await get('/despesas');
  for (const d of [
    { cat: '21.03', descricao: 'Energia - dezembro', valorPrevisto: 2000, previsao: 40 },
    { cat: '21.04', descricao: 'Agua - dezembro', valorPrevisto: 450, previsao: 45 },
    { cat: '21.07', descricao: 'Aluguel - janeiro', valorPrevisto: 4500, previsao: 55 },
    { cat: '21.08', descricao: 'Material de escritorio - reposicao', valorPrevisto: 600, previsao: 30 },
  ]) {
    if (despesas.some(x => x.descricao === d.descricao)) { resumo.pulados++; continue; }
    await tentar(`despesa ${d.descricao}`, () =>
      post('/despesas', { planoContaId: cats[d.cat], descricao: d.descricao, valorPrevisto: d.valorPrevisto, previsaoPagamento: dia(d.previsao) }));
  }

  // Remessa a cartorio: o titulo a receber vencido ha mais tempo
  const remessas = await get('/remessas-cartorio');
  if (cartorioId && receber['CR-2004'] && !remessas.length) {
    await tentar('remessa CR-2004', () =>
      post('/remessas-cartorio', { cartorioId, contaReceberId: receber['CR-2004'], observacao: 'Protesto por falta de pagamento' }));
  }
}

// =====================================================================
async function principal() {
  console.log(`API: ${API}\n`);
  try {
    await get('/plano-contas/analiticas');
  } catch {
    console.error('A API nao respondeu. Suba o MySQL e os microsservicos antes (ver README).');
    process.exit(1);
  }

  const cats = await popularPlanoDeContas();
  const ids = await popularPessoas();
  await popularTitulos('pagar', A_PAGAR, ids, cats);
  const receber = await popularTitulos('receber', A_RECEBER, ids, cats);
  await popularApoio(ids, cats, receber);

  console.log(`\nCriados: ${resumo.criados} | Ja existiam: ${resumo.pulados} | Falhas: ${resumo.falhas.length}`);
  for (const f of resumo.falhas) console.log('  - ' + f);
}

principal();
