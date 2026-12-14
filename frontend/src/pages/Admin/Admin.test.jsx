import { screen, waitFor, within } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { barbearia, pagina, usuarios } from '../../test/fixtures';
import { API, server } from '../../test/server';
import { entrarComo, gravador, renderizarApp } from '../../test/utils';

const lista = [
  { ...usuarios.cliente, ativo: true, dataCriacao: '2030-01-05T02:00:00Z' },
  { ...usuarios.admin, ativo: true, dataCriacao: '2030-01-01T12:00:00Z' },
];

describe('administração', () => {
  it('estatísticas da plataforma', async () => {
    entrarComo(usuarios.admin);
    server.use(http.get(`${API}/admin/estatisticas`, () => HttpResponse.json({
      usuarios: [{ role: 'CLIENTE', ativos: 4, inativos: 1 }, { role: 'ADMIN', ativos: 1, inativos: 0 }],
      barbearias: { ATIVA: 3, SUSPENSA: 1 },
      agendamentosNoMes: { CONFIRMED: 5, CANCELLED: 1 },
      agendamentosTotal: { CONFIRMED: 20, COMPLETED: 10 },
    })));
    renderizarApp('/admin');
    expect(await screen.findByText('4 no total')).toBeInTheDocument();
    expect(screen.getByText('Usuários ativos').nextSibling).toHaveTextContent('5');
    expect(screen.getByText('Agendamentos (total)').nextSibling).toHaveTextContent('30');
  });

  it('lista usuários (data no fuso de São Paulo) e cria usuário sem a opção BARBEIRO', async () => {
    entrarComo(usuarios.admin);
    const envio = gravador();
    const buscas = [];
    server.use(
      http.get(`${API}/usuarios`, ({ request }) => {
        buscas.push(Object.fromEntries(new URL(request.url).searchParams));
        return HttpResponse.json(pagina(lista));
      }),
      http.post(`${API}/usuarios`, async ({ request }) => {
        await envio.registrar(request);
        return HttpResponse.json({ ...usuarios.proprietario, ativo: true }, { status: 201 });
      }),
    );
    const { user } = renderizarApp('/admin/usuarios');
    expect(await screen.findByText('04/01/2030')).toBeInTheDocument(); // 02:00 UTC = 23:00 do dia anterior
    // o próprio admin não pode se desativar
    const linhaAdmin = screen.getByText('Admin Teste').closest('tr');
    expect(within(linhaAdmin).queryByRole('button', { name: 'Desativar' })).not.toBeInTheDocument();

    await user.selectOptions(screen.getByRole('combobox', { name: 'Perfil' }), 'CLIENTE');
    await waitFor(() => expect(buscas.at(-1)).toMatchObject({ role: 'CLIENTE', page: '0' }));

    await user.click(screen.getByRole('button', { name: 'Novo usuário' }));
    const dialogo = screen.getByRole('dialog', { name: 'Novo usuário' });
    const perfis = within(within(dialogo).getByRole('combobox', { name: 'Perfil' })).getAllByRole('option').map((o) => o.value);
    expect(perfis).toEqual(['CLIENTE', 'PROPRIETARIO', 'ADMIN']);
    await user.type(within(dialogo).getByLabelText(/^Nome/), 'Paula Teste');
    await user.type(within(dialogo).getByLabelText(/E-mail/), 'paula@exemplo.test');
    await user.selectOptions(within(dialogo).getByRole('combobox', { name: 'Perfil' }), 'PROPRIETARIO');
    await user.type(within(dialogo).getByLabelText(/Senha provisória/), 'provisoria1');
    await user.click(within(dialogo).getByRole('button', { name: 'Salvar' }));

    await waitFor(() => expect(envio.chamadas).toHaveLength(1));
    expect(envio.chamadas[0].corpo).toEqual({
      nome: 'Paula Teste', email: 'paula@exemplo.test', telefone: null, role: 'PROPRIETARIO', senhaProvisoria: 'provisoria1',
    });
  });

  it('suspensão de barbearia exige motivo', async () => {
    entrarComo(usuarios.admin);
    const envio = gravador();
    server.use(
      http.get(`${API}/admin/barbearias`, () => HttpResponse.json(pagina([{
        id: 1, nome: 'Barbearia Teste', bairro: 'Centro', cidade: 'São Paulo', estado: 'SP', status: 'ATIVA',
        proprietarioId: 30, proprietarioNome: 'Paula Teste', proprietarioEmail: 'paula@exemplo.test',
      }]))),
      http.patch(`${API}/barbearias/1/status`, async ({ request }) => {
        await envio.registrar(request);
        return HttpResponse.json({});
      }),
    );
    const { user } = renderizarApp('/admin/barbearias');
    await user.click(await screen.findByRole('button', { name: 'Suspender' }));
    const dialogo = screen.getByRole('dialog', { name: 'Suspender barbearia' });
    await user.click(within(dialogo).getByRole('button', { name: 'Suspender' }));
    expect(within(dialogo).getByText('Informe o motivo.')).toBeInTheDocument();
    await user.type(within(dialogo).getByLabelText(/Motivo da suspensão/), 'Denúncias de clientes');
    await user.click(within(dialogo).getByRole('button', { name: 'Suspender' }));
    await waitFor(() => expect(envio.chamadas[0].corpo).toEqual({ status: 'SUSPENSA', motivo: 'Denúncias de clientes' }));
  });

  it('define senha provisória e desativa conta pela edição', async () => {
    entrarComo(usuarios.admin);
    const senha = gravador();
    const edicao = gravador();
    server.use(
      http.get(`${API}/usuarios`, () => HttpResponse.json(pagina(lista))),
      http.patch(`${API}/usuarios/10/senha-provisoria`, async ({ request }) => {
        await senha.registrar(request);
        return new HttpResponse(null, { status: 204 });
      }),
      http.put(`${API}/usuarios/10`, async ({ request }) => {
        await edicao.registrar(request);
        return HttpResponse.json({ ...lista[0], ativo: false });
      }),
    );
    const { user } = renderizarApp('/admin/usuarios');
    const linha = (await screen.findByText('Ana Teste')).closest('tr');
    await user.click(within(linha).getByRole('button', { name: 'Senha provisória' }));
    let dialogo = screen.getByRole('dialog', { name: 'Definir senha provisória' });
    await user.type(within(dialogo).getByLabelText(/Nova senha provisória/), 'curta');
    await user.click(within(dialogo).getByRole('button', { name: 'Definir senha' }));
    expect(within(dialogo).getByLabelText(/Nova senha provisória/)).toBeInvalid();
    await user.clear(within(dialogo).getByLabelText(/Nova senha provisória/));
    await user.type(within(dialogo).getByLabelText(/Nova senha provisória/), 'provisoria2');
    await user.click(within(dialogo).getByRole('button', { name: 'Definir senha' }));
    await waitFor(() => expect(senha.chamadas[0]?.corpo).toEqual({ senhaProvisoria: 'provisoria2' }));

    await user.click(within(linha).getByRole('button', { name: 'Editar' }));
    dialogo = screen.getByRole('dialog', { name: 'Editar usuário' });
    expect(within(dialogo).getByText(/Perfil: Cliente/)).toBeInTheDocument();
    await user.click(within(dialogo).getByRole('checkbox', { name: 'Conta ativa' }));
    await user.click(within(dialogo).getByRole('button', { name: 'Salvar' }));
    await waitFor(() => expect(edicao.chamadas[0]?.corpo).toEqual({
      nome: 'Ana Teste', email: 'ana@exemplo.test', telefone: '11900000001', ativo: false,
    }));
  });

  it('reativa barbearia suspensa e corrige dados cadastrais', async () => {
    entrarComo(usuarios.admin);
    const status = gravador();
    const dados = gravador();
    server.use(
      http.get(`${API}/admin/barbearias`, () => HttpResponse.json(pagina([{
        id: 1, nome: 'Barbearia Teste', bairro: 'Centro', cidade: 'São Paulo', estado: 'SP', status: 'SUSPENSA',
        proprietarioId: 30, proprietarioNome: 'Paula Teste', proprietarioEmail: 'paula@exemplo.test',
      }]))),
      http.patch(`${API}/barbearias/1/status`, async ({ request }) => {
        await status.registrar(request);
        return HttpResponse.json({});
      }),
      http.get(`${API}/barbearias/1`, () => HttpResponse.json(barbearia)),
      http.put(`${API}/barbearias/1`, async ({ request }) => {
        await dados.registrar(request);
        return HttpResponse.json(barbearia);
      }),
    );
    const { user } = renderizarApp('/admin/barbearias');
    await user.click(await screen.findByRole('button', { name: 'Reativar' }));
    await user.click(within(screen.getByRole('dialog', { name: 'Reativar barbearia' })).getByRole('button', { name: 'Reativar' }));
    await waitFor(() => expect(status.chamadas[0]?.corpo).toEqual({ status: 'ATIVA' }));

    await user.click(screen.getByRole('button', { name: 'Editar' }));
    const dialogo = screen.getByRole('dialog', { name: 'Editar barbearia' });
    const nome = await within(dialogo).findByLabelText(/Nome da barbearia/);
    await user.clear(nome);
    await user.type(nome, 'Barbearia Renomeada');
    await user.click(within(dialogo).getByRole('button', { name: 'Salvar' }));
    await waitFor(() => expect(dados.chamadas[0]?.corpo).toMatchObject({ nome: 'Barbearia Renomeada', cep: '01001000', complemento: null }));
  });
});
