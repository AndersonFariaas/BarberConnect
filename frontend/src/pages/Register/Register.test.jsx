import { screen, waitFor } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { problema, usuarios } from '../../test/fixtures';
import { API, server } from '../../test/server';
import { gravador, localAtual, renderizarApp } from '../../test/utils';

async function preencher(user, { senha = 'senhaSegura1', confirmacao = senha } = {}) {
  await user.type(await screen.findByLabelText(/Nome completo/), 'Ana Teste');
  await user.type(screen.getByLabelText(/E-mail/), 'ana@exemplo.test');
  await user.type(screen.getByLabelText(/Celular/), '(11) 98765-4321');
  await user.type(screen.getByLabelText(/^Senha/), senha);
  await user.type(screen.getByLabelText(/Confirme a senha/), confirmacao);
}

describe('Cadastro', () => {
  it('exige senha forte, confirmação igual, maioridade e aceite dos termos', async () => {
    const { user } = renderizarApp('/cadastro');
    await preencher(user, { senha: 'fraca', confirmacao: 'outra' });
    await user.click(screen.getByRole('button', { name: 'Criar conta' }));
    expect(screen.getByLabelText(/^Senha/)).toHaveAccessibleDescription('A senha precisa ter pelo menos 8 caracteres.');
    expect(screen.getByRole('checkbox', { name: /18 anos/ })).toHaveAccessibleDescription('É preciso ter 18 anos ou mais.');
    expect(screen.getByRole('checkbox', { name: /Termos de Uso/ })).toBeInvalid();
  });

  it('cria conta de proprietário e entra direto na área dele', async () => {
    const envio = gravador();
    server.use(
      http.post(`${API}/auth/register`, async ({ request }) => {
        await envio.registrar(request);
        return HttpResponse.json({ token: 't', tipo: 'Bearer', expiraEm: '2999-01-01T00:00:00Z', usuario: usuarios.proprietario }, { status: 201 });
      }),
      http.get(`${API}/auth/me`, () => HttpResponse.json(usuarios.proprietario)),
      http.get(`${API}/barbearias/minhas`, () => HttpResponse.json([])),
    );
    const { user } = renderizarApp('/cadastro?perfil=proprietario');
    expect(await screen.findByRole('radio', { name: /Tenho barbearia/ })).toBeChecked();
    await preencher(user);
    await user.click(screen.getByRole('checkbox', { name: /18 anos/ }));
    await user.click(screen.getByRole('checkbox', { name: /Termos de Uso/ }));
    await user.click(screen.getByRole('button', { name: 'Criar conta' }));

    expect(await screen.findByRole('heading', { name: 'Cadastre sua barbearia' })).toBeInTheDocument();
    expect(localAtual()).toBe('/proprietario');
    expect(envio.chamadas[0].corpo).toEqual({
      perfil: 'PROPRIETARIO', nome: 'Ana Teste', email: 'ana@exemplo.test', telefone: '(11) 98765-4321',
      senha: 'senhaSegura1', maiorDeIdade: true, aceiteTermos: true,
    });
    expect(envio.chamadas[0].corpo).not.toHaveProperty('confirmacao');
  });

  it('mostra no campo o erro devolvido pela API (e-mail já cadastrado)', async () => {
    server.use(http.post(`${API}/auth/register`, () => HttpResponse.json(
      problema(409, 'E-mail já cadastrado.', { campos: [{ campo: 'email', mensagem: 'já está em uso' }] }), { status: 409 },
    )));
    const { user } = renderizarApp('/cadastro');
    await preencher(user);
    await user.click(screen.getByRole('checkbox', { name: /18 anos/ }));
    await user.click(screen.getByRole('checkbox', { name: /Termos de Uso/ }));
    await user.click(screen.getByRole('button', { name: 'Criar conta' }));
    await waitFor(() => expect(screen.getByLabelText(/E-mail/)).toHaveAccessibleDescription('já está em uso'));
    expect(screen.getByRole('alert')).toHaveTextContent('Confira os campos destacados.');
    expect(screen.getByLabelText(/E-mail/)).toHaveFocus();
  });
});
