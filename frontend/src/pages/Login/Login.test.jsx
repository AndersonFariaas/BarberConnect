import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { lazy, Suspense } from 'react';
import { MemoryRouter, Route, Routes, useLocation } from 'react-router-dom';
import { AuthProvider } from '../../contexts/AuthProvider';
import { ToastProvider } from '../../contexts/ToastProvider';
import { problema, usuarios } from '../../test/fixtures';
import { API, server } from '../../test/server';
import { localAtual, renderizarApp } from '../../test/utils';
import { Login } from './Login';

function loginResponde(usuario) {
  server.use(
    http.post(`${API}/auth/login`, () => HttpResponse.json({ token: 't', tipo: 'Bearer', expiraEm: '2999-01-01T00:00:00Z', usuario })),
    http.get(`${API}/auth/me`, () => HttpResponse.json(usuario)),
  );
}

async function preencher(user, email = 'ana@exemplo.test', senha = 'senha-de-teste1') {
  await user.type(await screen.findByLabelText(/E-mail/), email);
  await user.type(screen.getByLabelText(/Senha/), senha);
  await user.click(screen.getByRole('button', { name: 'Entrar' }));
}

describe('Login', () => {
  it('valida os campos antes de chamar a API', async () => {
    const { user } = renderizarApp('/login');
    await user.click(await screen.findByRole('button', { name: 'Entrar' }));
    expect(screen.getByLabelText(/E-mail/)).toHaveAccessibleDescription('Campo obrigatório.');
    expect(screen.getByLabelText(/Senha/)).toHaveAccessibleDescription('Campo obrigatório.');
    expect(screen.getByLabelText(/E-mail/)).toHaveFocus();
  });

  it('mostra a mensagem da API para credenciais inválidas', async () => {
    server.use(http.post(`${API}/auth/login`, () => HttpResponse.json(problema(401, 'E-mail ou senha inválidos.'), { status: 401 })));
    const { user } = renderizarApp('/login');
    await preencher(user);
    expect(await screen.findByRole('alert')).toHaveTextContent('E-mail ou senha inválidos.');
    expect(localAtual()).toBe('/login');
  });

  it('ignora redirect para outro site', async () => {
    loginResponde(usuarios.cliente);
    server.use(http.get(`${API}/dashboard/cliente`, () => HttpResponse.json({ proximoAgendamento: null, agendamentosFuturos: 0, limiteAgendamentosFuturos: 5, ultimosAtendimentos: [] })));
    const { user } = renderizarApp('/login?redirect=%2F%2Fmalicioso.test');
    await preencher(user);
    await waitFor(() => expect(localAtual()).toBe('/cliente'));
  });

  it('volta ao redirect mesmo quando a página de destino demora a carregar (regressão)', async () => {
    loginResponde(usuarios.cliente);
    // simula uma página carregada sob demanda (lazy) que leva um tempo para chegar
    const Lenta = lazy(() => new Promise((resolver) => setTimeout(() => resolver({ default: () => <h1>Destino</h1> }), 300)));
    function Local() {
      const { pathname } = useLocation();
      return <output data-testid="local">{pathname}</output>;
    }
    const user = userEvent.setup();
    render(
      <MemoryRouter initialEntries={['/login?redirect=%2Fdestino']}>
        <ToastProvider>
          <AuthProvider>
            <Suspense fallback={<p>Carregando…</p>}>
              <Routes>
                <Route path="/login" element={<Login />} />
                <Route path="/destino" element={<Lenta />} />
                <Route path="/cliente" element={<h1>Painel do cliente</h1>} />
              </Routes>
            </Suspense>
            <Local />
          </AuthProvider>
        </ToastProvider>
      </MemoryRouter>,
    );
    await preencher(user);
    expect(await screen.findByRole('heading', { name: 'Destino' })).toBeInTheDocument();
    expect(localAtual()).toBe('/destino');
  });
});
