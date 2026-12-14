import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { MemoryRouter, Route, Routes, useLocation } from 'react-router-dom';
import { App } from '../App';
import { AuthProvider } from '../contexts/AuthProvider';
import { ToastProvider } from '../contexts/ToastProvider';
import { API, server } from './server';

/** Simula uma sessão válida: token no localStorage e GET /auth/me respondendo com o usuário. */
export function entrarComo(usuario) {
  localStorage.setItem('bc.token', 'token-de-teste');
  localStorage.setItem('bc.expiraEm', new Date(Date.now() + 60 * 60 * 1000).toISOString());
  server.use(http.get(`${API}/auth/me`, () => HttpResponse.json(usuario)));
}

function LocalAtual() {
  const { pathname, search } = useLocation();
  return <output data-testid="local">{pathname + search}</output>;
}

/** Caminho + query da rota atual (o MemoryRouter não altera window.location). */
export const localAtual = () => screen.getByTestId('local').textContent;

/** Aplicação completa (rotas, layouts, provedores) a partir de uma rota. */
export function renderizarApp(rota = '/') {
  const user = userEvent.setup();
  const resultado = render(
    <MemoryRouter initialEntries={[rota]}>
      <App />
      <LocalAtual />
    </MemoryRouter>,
  );
  return { user, ...resultado };
}

/** Um componente isolado, com roteador e provedores de toast e autenticação. */
export function renderizar(ui, { rota = '/', caminho = '*' } = {}) {
  const user = userEvent.setup();
  const resultado = render(
    <MemoryRouter initialEntries={[rota]}>
      <ToastProvider>
        <AuthProvider>
          <Routes>
            <Route path={caminho} element={ui} />
          </Routes>
          <LocalAtual />
        </AuthProvider>
      </ToastProvider>
    </MemoryRouter>,
  );
  return { user, ...resultado };
}

/** Captura o corpo JSON das requisições que um handler recebeu. */
export function gravador() {
  const chamadas = [];
  return {
    chamadas,
    async registrar(request) {
      const texto = await request.clone().text();
      chamadas.push({ url: new URL(request.url), metodo: request.method, corpo: texto ? JSON.parse(texto) : null });
    },
  };
}
