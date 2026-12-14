import { screen, waitFor, within } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { barbeiros, problema, usuarios } from '../../test/fixtures';
import { API, server } from '../../test/server';
import { entrarComo, gravador, localAtual, renderizarApp } from '../../test/utils';
import { urlImagem } from '../../utils/imagem';
import padrao from '../../assets/barbearia-padrao.svg';

describe('perfil e senha', () => {
  it('barbeiro atualiza dados pessoais e perfil profissional', async () => {
    entrarComo(usuarios.barbeiro);
    const pessoal = gravador();
    const profissional = gravador();
    server.use(
      http.put(`${API}/usuarios/me`, async ({ request }) => {
        await pessoal.registrar(request);
        return HttpResponse.json({ ...usuarios.barbeiro, ativo: true });
      }),
      http.get(`${API}/barbeiros/5`, () => HttpResponse.json(barbeiros[0])),
      http.put(`${API}/barbeiros/5`, async ({ request }) => {
        await profissional.registrar(request);
        return HttpResponse.json(barbeiros[0]);
      }),
    );
    const { user } = renderizarApp('/perfil');
    const dados = (await screen.findByRole('heading', { name: 'Dados pessoais' })).closest('section');
    // o telefone aparece formatado no campo e vai só com dígitos para a API
    expect(within(dados).getByLabelText('Telefone')).toHaveValue('(11) 90000-0002');
    const nome = within(dados).getByLabelText(/Nome/);
    await user.clear(nome);
    await user.type(nome, 'Lucas Novo');
    await user.click(within(dados).getByRole('button', { name: 'Salvar' }));
    await waitFor(() => expect(pessoal.chamadas[0]?.corpo).toEqual({ nome: 'Lucas Novo', telefone: '11900000002' }));

    const prof = (await screen.findByRole('heading', { name: /Perfil profissional/ })).closest('section');
    expect(within(prof).getByText('Corte · Barba')).toBeInTheDocument();
    const especialidade = await within(prof).findByLabelText('Especialidade');
    await user.clear(especialidade);
    await user.click(within(prof).getByRole('button', { name: 'Salvar perfil profissional' }));
    // string vazia limpa o campo no backend (null significaria "manter")
    await waitFor(() => expect(profissional.chamadas[0]?.corpo).toEqual({ especialidade: '', descricao: 'Especialista em degradê.' }));
  });

  it('troca a senha provisória, registra o aceite dos termos e libera a área do perfil', async () => {
    let provisoria = true;
    const senha = gravador();
    entrarComo(usuarios.barbeiro);
    server.use(
      // conta criada pelo proprietário: senha provisória e termos ainda não aceitos
      http.get(`${API}/auth/me`, () => HttpResponse.json({ ...usuarios.barbeiro, deveAlterarSenha: provisoria, termosAceitos: !provisoria })),
      http.patch(`${API}/auth/senha`, async ({ request }) => {
        await senha.registrar(request);
        const corpo = await request.json();
        if (corpo.senhaAtual !== 'provisoria1') return HttpResponse.json(problema(400, 'Senha atual incorreta.', { campos: [{ campo: 'senhaAtual', mensagem: 'incorreta' }] }), { status: 400 });
        provisoria = false;
        return HttpResponse.json({ token: 'token-depois-da-troca', expiraEm: '2099-01-01T00:00:00Z', usuario: usuarios.barbeiro });
      }),
      http.get(`${API}/dashboard/barbeiro`, () => HttpResponse.json({ data: '2030-01-08', atendimentosDoDia: [], proximosAtendimentos: [], concluidosNoMes: 0, bloqueiosFuturos: [] })),
    );
    const { user } = renderizarApp('/barbeiro');
    expect(await screen.findByText('Defina uma senha pessoal')).toBeInTheDocument();

    await user.type(screen.getByLabelText(/Senha provisória/), 'errada123');
    await user.type(screen.getByLabelText(/^Nova senha/), 'minhaSenha9');
    await user.type(screen.getByLabelText(/Confirme a nova senha/), 'minhaSenha9');
    await user.click(screen.getByRole('button', { name: 'Salvar nova senha' }));
    // sem o aceite, nada é enviado
    const aceite = screen.getByRole('checkbox', { name: /Li e aceito os Termos de Uso/ });
    expect(aceite).toHaveAccessibleDescription('É preciso aceitar os Termos de Uso e a Política de Privacidade.');
    expect(senha.chamadas).toHaveLength(0);

    await user.click(aceite);
    await user.click(screen.getByRole('button', { name: 'Salvar nova senha' }));
    expect(await screen.findByText('incorreta')).toBeInTheDocument();
    expect(senha.chamadas[0].corpo).toEqual({ senhaAtual: 'errada123', novaSenha: 'minhaSenha9', aceiteTermos: true });

    await user.clear(screen.getByLabelText(/Senha provisória/));
    await user.type(screen.getByLabelText(/Senha provisória/), 'provisoria1');
    await user.click(screen.getByRole('button', { name: 'Salvar nova senha' }));
    expect(await screen.findByRole('heading', { name: 'Olá, Lucas!' })).toBeInTheDocument();
    expect(localAtual()).toBe('/barbeiro');
    // a API derruba o token antigo e devolve outro: a sessão continua com o novo
    expect(localStorage.getItem('bc.token')).toBe('token-depois-da-troca');
  });

  it('nova senha igual à atual é recusada antes de enviar', async () => {
    entrarComo(usuarios.cliente);
    const { user } = renderizarApp('/alterar-senha');
    await user.type(await screen.findByLabelText(/Senha atual/), 'mesmaSenha1');
    await user.type(screen.getByLabelText(/^Nova senha/), 'mesmaSenha1');
    await user.type(screen.getByLabelText(/Confirme a nova senha/), 'mesmaSenha1');
    await user.click(screen.getByRole('button', { name: 'Salvar nova senha' }));
    expect(screen.getByLabelText(/^Nova senha/)).toHaveAccessibleDescription('A nova senha precisa ser diferente da atual.');
    // quem já aceitou os termos no cadastro não vê o aceite de novo
    expect(screen.queryByRole('checkbox')).not.toBeInTheDocument();
  });
});

describe('imagem e notificações', () => {
  it('urlImagem usa a origem da API e cai na ilustração padrão', () => {
    expect(urlImagem('/uploads/barbearias/a.png')).toBe('http://localhost:8080/uploads/barbearias/a.png');
    expect(urlImagem(null)).toBe(padrao);
    expect(urlImagem('https://outro.test/x.png')).toBe(padrao); // só caminhos do próprio backend
  });

  it('toast pode ser fechado', async () => {
    entrarComo(usuarios.cliente);
    server.use(http.put(`${API}/usuarios/me`, () => HttpResponse.json({ ...usuarios.cliente, ativo: true })));
    const { user } = renderizarApp('/perfil');
    await user.click(await screen.findByRole('button', { name: 'Salvar' }));
    expect(await screen.findByText('Dados atualizados.')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Fechar notificação' }));
    expect(screen.queryByText('Dados atualizados.')).not.toBeInTheDocument();
  });
});
