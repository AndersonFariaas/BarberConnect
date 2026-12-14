import { http, HttpResponse } from 'msw';
import { problema } from '../test/fixtures';
import { API, server } from '../test/server';
import { ErroApi, http as cliente, normalizarErro, ouvirEventosDaApi } from './api';
import { salvarSessao, tokenAtual } from './sessao';

function sessaoValida() {
  salvarSessao({ token: 'abc', expiraEm: new Date(Date.now() + 60_000).toISOString() });
}

describe('normalizarErro', () => {
  it('sem resposta: erro de conexão', () => {
    const erro = normalizarErro({ message: 'Network Error' });
    expect(erro).toBeInstanceOf(ErroApi);
    expect(erro.status).toBe(0);
    expect(erro.mensagem).toMatch(/conexão/);
  });

  it('usa o detail do ProblemDetail e mapeia erros por campo', () => {
    const erro = normalizarErro({
      response: { status: 400, data: problema(400, 'Dados inválidos.', { campos: [{ campo: 'email', mensagem: 'inválido' }] }) },
    });
    expect(erro.mensagem).toBe('Dados inválidos.');
    expect(erro.campos).toEqual({ email: 'inválido' });
  });

  it('preserva código e dados extras (ex.: conflitos)', () => {
    const erro = normalizarErro({
      response: { status: 409, data: problema(409, 'Ocupado.', { codigo: 'OCUPADO', conflitos: [{ agendamentoId: 1 }] }) },
    });
    expect(erro.codigo).toBe('OCUPADO');
    expect(erro.dados.conflitos).toHaveLength(1);
  });

  it('nunca mostra detalhes internos de erro 5xx', () => {
    const erro = normalizarErro({ response: { status: 500, data: problema(500, 'NullPointerException em X') } });
    expect(erro.mensagem).not.toMatch(/NullPointer/);
    expect(erro.mensagem).toMatch(/erro inesperado/);
  });

  it('429 informa o tempo de espera em minutos, sem repetir o "aguarde" da API', () => {
    const corpo = { status: 429, detail: 'Muitas tentativas em pouco tempo. Aguarde alguns minutos e tente novamente.' };
    const erro = normalizarErro({ response: { status: 429, data: corpo, headers: { 'retry-after': '900' } } });
    expect(erro.mensagem).toBe('Muitas tentativas em pouco tempo. Tente de novo em 15 min.');
    // sem o cabeçalho, fica o texto da própria API
    expect(normalizarErro({ response: { status: 429, data: corpo, headers: {} } }).mensagem).toBe(corpo.detail);
  });
});

describe('cliente HTTP', () => {
  it('envia o token no cabeçalho Authorization', async () => {
    sessaoValida();
    let cabecalho;
    server.use(http.get(`${API}/teste`, ({ request }) => {
      cabecalho = request.headers.get('authorization');
      return HttpResponse.json({ ok: true });
    }));
    await expect(cliente.get('/teste')).resolves.toEqual({ ok: true });
    expect(cabecalho).toBe('Bearer abc');
  });

  it('não envia filtros vazios', async () => {
    let busca;
    server.use(http.get(`${API}/teste`, ({ request }) => {
      busca = new URL(request.url).search;
      return HttpResponse.json([]);
    }));
    await cliente.get('/teste', { nome: '', cidade: 'São Paulo', bairro: null });
    expect(busca).toBe('?cidade=S%C3%A3o+Paulo');
  });

  it('avisa "sessao-expirada" quando um token é recusado com 401', async () => {
    sessaoValida();
    const eventos = [];
    const parar = ouvirEventosDaApi((e) => eventos.push(e));
    server.use(http.get(`${API}/teste`, () => HttpResponse.json(problema(401, 'Token inválido'), { status: 401 })));
    await expect(cliente.get('/teste')).rejects.toMatchObject({ status: 401 });
    expect(eventos).toEqual(['sessao-expirada']);
    parar();
  });

  it('401 sem token (ex.: login errado) não é sessão expirada', async () => {
    const eventos = [];
    const parar = ouvirEventosDaApi((e) => eventos.push(e));
    server.use(http.post(`${API}/auth/login`, () => HttpResponse.json(problema(401, 'E-mail ou senha inválidos.'), { status: 401 })));
    await expect(cliente.post('/auth/login', {})).rejects.toMatchObject({ mensagem: 'E-mail ou senha inválidos.' });
    expect(eventos).toEqual([]);
    parar();
  });

  it('avisa "senha-provisoria" no 403 com esse código', async () => {
    sessaoValida();
    const eventos = [];
    const parar = ouvirEventosDaApi((e) => eventos.push(e));
    server.use(http.get(`${API}/teste`, () => HttpResponse.json(problema(403, 'Troque a senha', { codigo: 'SENHA_PROVISORIA' }), { status: 403 })));
    await expect(cliente.get('/teste')).rejects.toMatchObject({ status: 403 });
    expect(eventos).toEqual(['senha-provisoria']);
    parar();
  });
});

describe('sessão', () => {
  it('descarta token vencido', () => {
    salvarSessao({ token: 'velho', expiraEm: new Date(Date.now() - 1000).toISOString() });
    expect(tokenAtual()).toBeNull();
    expect(localStorage.getItem('bc.token')).toBeNull();
  });
});
