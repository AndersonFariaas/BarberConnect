import { screen, waitFor, within } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { barbearia, barbeiros, horarios, problema, resumoBarbearia, servicos, usuarios } from '../../test/fixtures';
import { api } from '../../services/api';
import { API, server } from '../../test/server';
import { entrarComo, gravador, renderizarApp } from '../../test/utils';

function comBarbearia(extra = []) {
  entrarComo(usuarios.proprietario);
  server.use(http.get(`${API}/barbearias/minhas`, () => HttpResponse.json([resumoBarbearia])), ...extra);
}

const painel = {
  barbeariaId: 1, barbeariaNome: 'Barbearia Teste', barbeirosAtivos: 0, servicosAtivos: 0,
  agendamentosHoje: 0, agendamentosFuturos: 0, concluidosNoMes: 0, canceladosNoMes: 0, faltasNoMes: 0,
};

describe('área do proprietário', () => {
  it('sem barbearia, convida a cadastrar a primeira', async () => {
    entrarComo(usuarios.proprietario);
    server.use(http.get(`${API}/barbearias/minhas`, () => HttpResponse.json([])));
    renderizarApp('/proprietario/servicos');
    expect(await screen.findByRole('heading', { level: 1, name: 'Cadastre sua barbearia' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Cadastrar barbearia' })).toHaveAttribute('href', '/proprietario/barbearias?nova=1');
  });

  it('painel lista o que falta para abrir a agenda online', async () => {
    comBarbearia([
      http.get(`${API}/dashboard/proprietario`, () => HttpResponse.json(painel)),
      http.get(`${API}/barbearias/1`, () => HttpResponse.json({
        ...barbearia, agendavel: false, motivoIndisponibilidade: 'Cadastre serviços e barbeiros.', servicos: [], barbeiros: [],
      })),
    ]);
    renderizarApp('/proprietario');
    expect(await screen.findByText('Cadastre serviços e barbeiros.')).toBeInTheDocument();
    expect(screen.getByText(/Horário de funcionamento cadastrado — feito/)).toBeInTheDocument();
    expect(screen.getByText(/Ao menos um serviço ativo/).querySelector('a')).toHaveAttribute('href', '/proprietario/servicos');
  });

  it('cadastra serviço convertendo preço com vírgula e duração para números', async () => {
    const envio = gravador();
    let lista = [];
    comBarbearia([
      http.get(`${API}/servicos`, () => HttpResponse.json(lista)),
      http.post(`${API}/servicos`, async ({ request }) => {
        await envio.registrar(request);
        lista = [{ ...servicos[0], id: 200, nome: 'Pigmentação', preco: 39.9, duracaoMinutos: 45 }];
        return HttpResponse.json(lista[0], { status: 201 });
      }),
    ]);
    const { user } = renderizarApp('/proprietario/servicos');
    await user.click(await screen.findByRole('button', { name: 'Novo serviço' }));
    const dialogo = screen.getByRole('dialog', { name: 'Novo serviço' });
    await user.type(within(dialogo).getByLabelText(/Nome/), 'Pigmentação');
    await user.type(within(dialogo).getByLabelText(/Preço/), '39,90');
    await user.clear(within(dialogo).getByLabelText(/Duração/));
    await user.type(within(dialogo).getByLabelText(/Duração/), '45');
    await user.click(within(dialogo).getByRole('button', { name: 'Salvar' }));

    expect(await screen.findByRole('cell', { name: /Pigmentação/ })).toBeInTheDocument();
    expect(envio.chamadas[0].corpo).toEqual({
      barbeariaId: 1, nome: 'Pigmentação', descricao: null, preco: 39.9, duracaoMinutos: 45, ativo: true,
    });
  });

  it('horário que deixaria atendimentos fora do expediente mostra a recusa da API', async () => {
    comBarbearia([
      http.get(`${API}/horarios-funcionamento`, () => HttpResponse.json(horarios)),
      http.put(`${API}/horarios-funcionamento/1`, () => HttpResponse.json(
        problema(409, 'A alteração deixaria 2 agendamento(s) fora do expediente.', { quantidade: 2 }), { status: 409 },
      )),
    ]);
    const { user } = renderizarApp('/proprietario/horarios');
    const segunda = await screen.findByRole('group', { name: 'Segunda-feira' });
    const salvar = within(segunda).getByRole('button', { name: 'Salvar' });
    expect(salvar).toBeDisabled(); // nada mudou ainda

    const fecha = within(segunda).getByLabelText('Fecha');
    await user.clear(fecha);
    await user.type(fecha, '08:00');
    await user.click(salvar);
    expect(within(segunda).getByRole('alert')).toHaveTextContent('O fechamento precisa ser depois da abertura.');

    await user.clear(fecha);
    await user.type(fecha, '17:00');
    await user.click(salvar);
    expect(await within(segunda).findByText('A alteração deixaria 2 agendamento(s) fora do expediente.')).toBeInTheDocument();
  });

  it('bloqueio sobre atendimentos marcados lista os conflitos', async () => {
    comBarbearia([
      http.get(`${API}/barbeiros`, () => HttpResponse.json(barbeiros)),
      http.get(`${API}/disponibilidade/bloqueios`, () => HttpResponse.json([])),
      http.post(`${API}/disponibilidade/bloqueios`, () => HttpResponse.json(problema(409, 'O período tem 1 agendamento(s) ativo(s).', {
        conflitos: [{ agendamentoId: 7, data: '2030-01-08', horarioInicio: '10:00:00', horarioFim: '10:30:00', cliente: 'Ana Teste' }],
      }), { status: 409 })),
    ]);
    const { user } = renderizarApp('/proprietario/bloqueios');
    expect(await screen.findByText('Nenhum bloqueio cadastrado')).toBeInTheDocument();
    await user.type(screen.getByLabelText(/^Data/), '2030-01-08');
    await user.type(screen.getByLabelText(/Início/), '10:00');
    await user.type(screen.getByLabelText(/^Fim/), '11:00');
    await user.click(screen.getByRole('button', { name: 'Cadastrar' }));
    expect(await screen.findByText('Há atendimentos marcados neste período')).toBeInTheDocument();
    expect(screen.getByText(/10:00–10:30 · Ana Teste/)).toBeInTheDocument();
    // um único alerta, com a lista (a mensagem genérica do 409 não aparece junto)
    expect(screen.getAllByRole('alert')).toHaveLength(1);
    expect(screen.queryByText('O período tem 1 agendamento(s) ativo(s).')).not.toBeInTheDocument();
  });

  it('cadastra barbeiro novo com senha provisória e serviços', async () => {
    const envio = gravador();
    comBarbearia([
      http.get(`${API}/barbeiros`, () => HttpResponse.json([])),
      http.get(`${API}/servicos`, () => HttpResponse.json(servicos)),
      http.post(`${API}/barbeiros`, async ({ request }) => {
        await envio.registrar(request);
        return HttpResponse.json(barbeiros[0], { status: 201 });
      }),
    ]);
    const { user } = renderizarApp('/proprietario/barbeiros');
    await user.click(await screen.findByRole('button', { name: 'Adicionar barbeiro' }));
    const dialogo = screen.getByRole('dialog', { name: 'Adicionar barbeiro' });
    await user.type(within(dialogo).getByLabelText(/^Nome/), 'Novo Barbeiro');
    await user.type(within(dialogo).getByLabelText(/E-mail de acesso/), 'novo@exemplo.test');
    await user.type(within(dialogo).getByLabelText(/Telefone/), '11999990000');
    await user.type(within(dialogo).getByLabelText(/Senha provisória/), 'provisoria1');
    await user.click(within(dialogo).getByRole('checkbox', { name: 'Corte' }));
    await user.click(within(dialogo).getByRole('button', { name: 'Cadastrar' }));

    await waitFor(() => expect(envio.chamadas).toHaveLength(1));
    expect(envio.chamadas[0].corpo).toEqual({
      barbeariaId: 1, vincularProprietario: false, nome: 'Novo Barbeiro', email: 'novo@exemplo.test',
      telefone: '11999990000', senhaProvisoria: 'provisoria1', especialidade: '', descricao: '', servicoIds: [100],
    });
  });

  it('cadastra a primeira barbearia e depois a inativa com confirmação', async () => {
    entrarComo(usuarios.proprietario);
    const criacao = gravador();
    let minhas = [];
    let inativada = false;
    server.use(
      http.get(`${API}/barbearias/minhas`, () => HttpResponse.json(minhas)),
      http.post(`${API}/barbearias`, async ({ request }) => {
        await criacao.registrar(request);
        minhas = [{ ...resumoBarbearia, id: 2, nome: 'Nova Casa' }];
        return HttpResponse.json({ ...barbearia, id: 2, nome: 'Nova Casa' }, { status: 201 });
      }),
      http.delete(`${API}/barbearias/2`, () => {
        inativada = true;
        minhas = [{ ...minhas[0], status: 'INATIVA' }];
        return new HttpResponse(null, { status: 204 });
      }),
    );
    const { user } = renderizarApp('/proprietario/barbearias?nova=1');
    const dialogo = await screen.findByRole('dialog', { name: 'Nova barbearia' });
    await user.click(within(dialogo).getByRole('button', { name: 'Cadastrar' }));
    expect(within(dialogo).getByLabelText(/Nome da barbearia/)).toHaveAccessibleDescription('Campo obrigatório.');

    await user.type(within(dialogo).getByLabelText(/Nome da barbearia/), '  Nova Casa ');
    await user.type(within(dialogo).getByLabelText(/Telefone/), '(11) 3333-4444');
    await user.type(within(dialogo).getByLabelText(/CEP/), '01001-000');
    await user.type(within(dialogo).getByLabelText(/Endereço/), 'Praça da Sé');
    await user.type(within(dialogo).getByLabelText(/Número/), '1');
    await user.type(within(dialogo).getByLabelText(/Bairro/), 'Sé');
    await user.type(within(dialogo).getByLabelText(/Cidade/), 'São Paulo');
    await user.selectOptions(within(dialogo).getByRole('combobox', { name: /Estado/ }), 'SP');
    await user.click(within(dialogo).getByRole('button', { name: 'Cadastrar' }));

    expect(await screen.findByRole('heading', { name: 'Nova Casa' })).toBeInTheDocument();
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    expect(criacao.chamadas[0].corpo).toEqual({
      nome: 'Nova Casa', descricao: null, telefone: '(11) 3333-4444', email: null, cep: '01001-000', endereco: 'Praça da Sé',
      numero: '1', complemento: null, bairro: 'Sé', cidade: 'São Paulo', estado: 'SP',
    });

    await user.click(screen.getByRole('button', { name: 'Inativar' }));
    await user.click(within(screen.getByRole('dialog', { name: 'Inativar barbearia' })).getByRole('button', { name: 'Inativar' }));
    expect(await screen.findByText('Inativa')).toBeInTheDocument();
    expect(inativada).toBe(true);
  });

  it('desativa barbeiro com confirmação e permite reativar', async () => {
    let ativo = true;
    const reativacao = gravador();
    comBarbearia([
      http.get(`${API}/barbeiros`, () => HttpResponse.json([{ ...barbeiros[0], ativo }])),
      http.get(`${API}/servicos`, () => HttpResponse.json(servicos)),
      http.delete(`${API}/barbeiros/5`, () => {
        ativo = false;
        return new HttpResponse(null, { status: 204 });
      }),
      http.put(`${API}/barbeiros/5`, async ({ request }) => {
        await reativacao.registrar(request);
        ativo = true;
        return HttpResponse.json(barbeiros[0]);
      }),
    ]);
    const { user } = renderizarApp('/proprietario/barbeiros');
    await user.click(await screen.findByRole('button', { name: 'Desativar' }));
    await user.click(within(screen.getByRole('dialog', { name: 'Desativar barbeiro' })).getByRole('button', { name: 'Desativar' }));
    await user.click(await screen.findByRole('button', { name: 'Reativar' }));
    expect(await screen.findByRole('button', { name: 'Desativar' })).toBeInTheDocument();
    // só { ativo: true }: os serviços autorizados são mantidos
    expect(reativacao.chamadas[0].corpo).toEqual({ ativo: true });
  });

  it('edita barbeiro: texto vazio limpa a especialidade e os serviços marcados são enviados', async () => {
    const edicao = gravador();
    comBarbearia([
      http.get(`${API}/barbeiros`, () => HttpResponse.json(barbeiros)),
      http.get(`${API}/servicos`, () => HttpResponse.json(servicos)),
      http.put(`${API}/barbeiros/5`, async ({ request }) => {
        await edicao.registrar(request);
        return HttpResponse.json(barbeiros[0]);
      }),
    ]);
    const { user } = renderizarApp('/proprietario/barbeiros');
    await user.click(await screen.findByRole('button', { name: 'Editar' }));
    const dialogo = screen.getByRole('dialog', { name: 'Editar Lucas Teste' });
    expect(within(dialogo).getByRole('checkbox', { name: 'Barba' })).toBeChecked();
    await user.clear(within(dialogo).getByLabelText('Especialidade'));
    await user.click(within(dialogo).getByRole('checkbox', { name: 'Barba' }));
    await user.click(within(dialogo).getByRole('button', { name: 'Salvar' }));
    await waitFor(() => expect(edicao.chamadas[0]?.corpo).toEqual({
      especialidade: '', descricao: 'Especialista em degradê.', servicoIds: [100],
    }));
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });

  it('envia a imagem da barbearia no campo "arquivo" e recarrega a lista', async () => {
    // O jsdom não consegue transmitir o corpo multipart de um File pelo XHR (a requisição fica
    // pendente), então a chamada é interceptada no Axios. O endpoint de upload é testado no backend.
    const envio = vi.spyOn(api, 'post').mockResolvedValue({ data: { ...barbearia, imagem: '/uploads/barbearias/1.png' } });
    let listagens = 0;
    entrarComo(usuarios.proprietario);
    server.use(http.get(`${API}/barbearias/minhas`, () => {
      listagens += 1;
      return HttpResponse.json([resumoBarbearia]);
    }));
    const { user } = renderizarApp('/proprietario/barbearias');
    await user.upload(await screen.findByLabelText('Imagem de apresentação'), new File(['png'], 'fachada.png', { type: 'image/png' }));
    expect(screen.getByRole('img', { name: 'Pré-visualização da nova imagem' })).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Enviar imagem' }));

    expect(await screen.findByText('Imagem atualizada.')).toBeInTheDocument();
    const [url, corpo] = envio.mock.calls[0];
    expect(url).toBe('/barbearias/1/imagem');
    expect(corpo).toBeInstanceOf(FormData);
    expect(corpo.get('arquivo')).toMatchObject({ name: 'fachada.png', type: 'image/png' });
    await waitFor(() => expect(listagens).toBe(2));
  });
});
