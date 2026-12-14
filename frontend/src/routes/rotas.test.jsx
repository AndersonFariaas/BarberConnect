import { screen, waitFor } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { pagina, resumoBarbearia, usuarios } from '../test/fixtures';
import { API, server } from '../test/server';
import { entrarComo, localAtual, renderizarApp } from '../test/utils';
import { tituloDaRota } from './titulos';

describe('rotas e permissões', () => {
  it('visitante em página protegida vai ao login com retorno', async () => {
    renderizarApp('/cliente/agendamentos');
    await waitFor(() => expect(localAtual()).toBe('/login?redirect=%2Fcliente%2Fagendamentos'));
    expect(await screen.findByRole('heading', { name: 'Entrar' })).toBeInTheDocument();
  });

  it('perfil sem permissão vê "acesso negado"', async () => {
    entrarComo(usuarios.cliente);
    renderizarApp('/admin/usuarios');
    expect(await screen.findByRole('heading', { name: 'Acesso negado' })).toBeInTheDocument();
    expect(localAtual()).toBe('/acesso-negado');
  });

  it('senha provisória força a troca de senha', async () => {
    entrarComo({ ...usuarios.barbeiro, deveAlterarSenha: true });
    renderizarApp('/barbeiro');
    expect(await screen.findByText('Defina uma senha pessoal')).toBeInTheDocument();
    expect(localAtual()).toBe('/alterar-senha');
  });

  it('rota desconhecida mostra "página não encontrada"', async () => {
    server.use(http.get(`${API}/barbearias/destaques`, () => HttpResponse.json([])));
    renderizarApp('/nao-existe');
    expect(await screen.findByRole('heading', { name: 'Página não encontrada' })).toBeInTheDocument();
  });

  it('token vencido é descartado sem chamar a API', async () => {
    localStorage.setItem('bc.token', 'velho');
    localStorage.setItem('bc.expiraEm', new Date(Date.now() - 1000).toISOString());
    server.use(
      http.get(`${API}/barbearias/destaques`, () => HttpResponse.json([resumoBarbearia])),
      http.get(`${API}/barbearias/filtros`, () => HttpResponse.json({ cidades: [], bairros: [], servicos: [] })),
    );
    renderizarApp('/');
    expect(await screen.findByRole('link', { name: 'Entrar' })).toBeInTheDocument();
    expect(localStorage.getItem('bc.token')).toBeNull();
  });

  it('cada rota tem título próprio na aba', () => {
    expect(tituloDaRota('/barbearias/3/agendar')).toBe('Agendar horário · BarberConnect');
    expect(tituloDaRota('/proprietario/servicos')).toBe('Serviços · BarberConnect');
    expect(tituloDaRota('/xyz')).toBe('Página não encontrada · BarberConnect');
  });
});

describe('sessão', () => {
  it('login guarda o token e leva à área do perfil', async () => {
    server.use(
      http.post(`${API}/auth/login`, () => HttpResponse.json({ token: 'novo', tipo: 'Bearer', expiraEm: '2999-01-01T00:00:00Z', usuario: usuarios.admin })),
      http.get(`${API}/auth/me`, () => HttpResponse.json(usuarios.admin)),
      http.get(`${API}/admin/estatisticas`, () => HttpResponse.json({ usuarios: [], barbearias: {}, agendamentosNoMes: {}, agendamentosTotal: {} })),
    );
    const { user } = renderizarApp('/login');
    await user.type(await screen.findByLabelText(/E-mail/), 'admin@exemplo.test');
    await user.type(screen.getByLabelText(/Senha/), 'senha-de-teste1');
    await user.click(screen.getByRole('button', { name: 'Entrar' }));
    expect(await screen.findByRole('heading', { name: 'Administração' })).toBeInTheDocument();
    expect(localStorage.getItem('bc.token')).toBe('novo');
  });

  it('sessão expirada durante o uso volta ao login com aviso', async () => {
    entrarComo(usuarios.cliente);
    server.use(http.get(`${API}/dashboard/cliente`, () => HttpResponse.json({ status: 401, detail: 'Token expirado' }, { status: 401 })));
    renderizarApp('/cliente');
    expect(await screen.findByText('Sua sessão expirou. Entre novamente para continuar.')).toBeInTheDocument();
    expect(localAtual()).toBe('/login?expirada=1&redirect=%2Fcliente');
    expect(localStorage.getItem('bc.token')).toBeNull();
  });

  it('sair de uma página protegida leva ao início, sem passar pelo login (regressão)', async () => {
    entrarComo(usuarios.cliente);
    server.use(
      http.get(`${API}/dashboard/cliente`, () => HttpResponse.json({ proximoAgendamento: null, agendamentosFuturos: 0, limiteAgendamentosFuturos: 5, ultimosAtendimentos: [] })),
      http.get(`${API}/barbearias/destaques`, () => HttpResponse.json([])),
      http.get(`${API}/barbearias/filtros`, () => HttpResponse.json({ cidades: [], bairros: [], servicos: [] })),
    );
    sessionStorage.setItem('bc.agendamento.1', JSON.stringify({ barbeiroId: 5, observacao: 'Texto pessoal' }));
    sessionStorage.setItem('outra.chave', 'fica');
    const { user } = renderizarApp('/cliente');
    await user.click(await screen.findByRole('button', { name: 'Sair' }));
    await waitFor(() => expect(localAtual()).toBe('/'));
    expect(localStorage.getItem('bc.token')).toBeNull();
    // o rascunho do agendamento não fica para a próxima pessoa no mesmo navegador
    expect(sessionStorage.getItem('bc.agendamento.1')).toBeNull();
    expect(sessionStorage.getItem('outra.chave')).toBe('fica');
    expect(screen.getByRole('link', { name: 'Entrar' })).toBeInTheDocument();
  });
});

describe('vitrine pública', () => {
  it('home mostra destaques e a busca leva à pesquisa', async () => {
    server.use(
      http.get(`${API}/barbearias/destaques`, () => HttpResponse.json([resumoBarbearia])),
      http.get(`${API}/barbearias/filtros`, () => HttpResponse.json({ cidades: ['São Paulo'], bairros: [], servicos: [] })),
      http.get(`${API}/barbearias`, () => HttpResponse.json(pagina([resumoBarbearia]))),
    );
    const { user } = renderizarApp('/');
    expect(await screen.findByRole('link', { name: 'Barbearia Teste' })).toHaveAttribute('href', '/barbearias/1');
    await user.type(screen.getByPlaceholderText('Nome da barbearia'), 'Teste');
    await user.selectOptions(await screen.findByRole('combobox', { name: 'Cidade' }), 'São Paulo');
    await user.click(screen.getByRole('button', { name: 'Buscar' }));
    await waitFor(() => expect(localAtual()).toBe('/barbearias?nome=Teste&cidade=S%C3%A3o+Paulo'));
  });
});
