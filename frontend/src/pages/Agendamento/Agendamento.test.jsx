import { screen, waitFor, within } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { agendamento, barbearia, problema, usuarios } from '../../test/fixtures';
import { API, server } from '../../test/server';
import { entrarComo, gravador, localAtual, renderizarApp } from '../../test/utils';

// Segunda-feira, 07/01/2030, 09:00 em São Paulo. Só o relógio é simulado.
beforeEach(() => {
  vi.useFakeTimers({ toFake: ['Date'] });
  vi.setSystemTime(new Date('2030-01-07T12:00:00Z'));
});
afterEach(() => vi.useRealTimers());

function apiDoAgendamento({ horarios = ['09:00', '09:30', '14:00'], criar } = {}) {
  const consultas = [];
  server.use(
    http.get(`${API}/barbearias/1`, () => HttpResponse.json(barbearia)),
    http.get(`${API}/disponibilidade/dias`, () => HttpResponse.json({ mes: '2030-01', dias: ['2030-01-08', '2030-01-09'] })),
    http.get(`${API}/disponibilidade`, ({ request }) => {
      consultas.push(new URL(request.url).searchParams.get('data'));
      const lista = typeof horarios === 'function' ? horarios(consultas.length) : horarios;
      return HttpResponse.json({ data: '2030-01-08', barbeiroId: 5, servicoId: 100, duracaoMinutos: 30, preco: 50, horarios: lista });
    }),
    ...(criar ? [http.post(`${API}/agendamentos`, criar)] : []),
  );
  return consultas;
}

async function escolherAteRevisao(user) {
  await user.click(await screen.findByRole('button', { name: /Lucas Teste/ }));
  await user.click(await screen.findByRole('button', { name: /^Corte/ }));
  await user.click(await screen.findByRole('button', { name: 'terça-feira, 8 de janeiro' }));
  await user.click(await screen.findByRole('button', { name: '09:30' }));
  await user.click(screen.getByRole('button', { name: 'Continuar' }));
  return screen.findByRole('heading', { name: 'Confira e confirme' });
}

describe('agendamento guiado', () => {
  it('cliente escolhe profissional, serviço, dia e horário e confirma', async () => {
    entrarComo(usuarios.cliente);
    const envio = gravador();
    apiDoAgendamento({
      criar: async ({ request }) => {
        await envio.registrar(request);
        return HttpResponse.json(agendamento({ data: '2030-01-08', horarioInicio: '09:30:00', horarioFim: '10:00:00' }), { status: 201 });
      },
    });
    const { user } = renderizarApp('/barbearias/1/agendar');

    expect(await screen.findByRole('heading', { name: 'Com quem você quer ser atendido?' })).toBeInTheDocument();
    await escolherAteRevisao(user);
    const resumo = screen.getByRole('heading', { name: 'Confira e confirme' }).parentElement;
    expect(within(resumo).getByText('Terça-feira, 8 de janeiro às 09:30', { exact: false })).toBeInTheDocument();
    await user.type(screen.getByLabelText('Observação para o barbeiro'), 'Máquina 2 nas laterais');
    await user.click(screen.getByRole('button', { name: 'Confirmar agendamento' }));

    expect(await screen.findByRole('heading', { name: 'Agendamento confirmado' })).toBeInTheDocument();
    expect(envio.chamadas[0].corpo).toEqual({
      barbeariaId: 1, barbeiroId: 5, servicoId: 100, data: '2030-01-08', horarioInicio: '09:30', observacao: 'Máquina 2 nas laterais',
    });
    expect(sessionStorage.getItem('bc.agendamento.1')).toBeNull();
  });

  it('horário ocupado (409) volta à escolha de horário com a lista atualizada', async () => {
    entrarComo(usuarios.cliente);
    const consultas = apiDoAgendamento({
      horarios: (n) => (n === 1 ? ['09:00', '09:30'] : ['09:00']),
      criar: () => HttpResponse.json(problema(409, 'Este horário acabou de ser reservado.', { codigo: 'OCUPADO' }), { status: 409 }),
    });
    const { user } = renderizarApp('/barbearias/1/agendar');
    await escolherAteRevisao(user);
    await user.click(screen.getByRole('button', { name: 'Confirmar agendamento' }));

    expect(await screen.findByRole('heading', { name: 'Quando?' })).toBeInTheDocument();
    expect(await screen.findByText('Este horário acabou de ser reservado.')).toBeInTheDocument(); // toast
    await waitFor(() => expect(consultas.length).toBe(2));
    expect(await screen.findByRole('button', { name: '09:00' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: '09:30' })).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Continuar' })).toBeDisabled();
  });

  it('erro de regra que não é de horário aparece na revisão', async () => {
    entrarComo(usuarios.cliente);
    apiDoAgendamento({
      criar: () => HttpResponse.json(problema(422, 'Você já tem 5 agendamentos futuros.', { codigo: 'LIMITE_AGENDAMENTOS' }), { status: 422 }),
    });
    const { user } = renderizarApp('/barbearias/1/agendar');
    await escolherAteRevisao(user);
    await user.click(screen.getByRole('button', { name: 'Confirmar agendamento' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Você já tem 5 agendamentos futuros.');
    expect(screen.getByRole('heading', { name: 'Confira e confirme' })).toBeInTheDocument();
  });

  it('visitante guarda a escolha, entra e volta à revisão (regressão do retorno pós-login)', async () => {
    apiDoAgendamento();
    server.use(
      http.post(`${API}/auth/login`, () => HttpResponse.json({ token: 't', tipo: 'Bearer', expiraEm: '2999-01-01T00:00:00Z', usuario: usuarios.cliente })),
      http.get(`${API}/auth/me`, () => HttpResponse.json(usuarios.cliente)),
    );
    const { user } = renderizarApp('/barbearias/1/agendar');
    await escolherAteRevisao(user);
    await user.click(screen.getByRole('button', { name: 'Entrar para confirmar' }));
    await waitFor(() => expect(localAtual()).toBe('/login?redirect=%2Fbarbearias%2F1%2Fagendar'));
    expect(JSON.parse(sessionStorage.getItem('bc.agendamento.1'))).toMatchObject({ barbeiroId: 5, servicoId: 100, horario: '09:30' });

    await user.type(await screen.findByLabelText(/E-mail/), 'ana@exemplo.test');
    await user.type(screen.getByLabelText(/Senha/), 'senha-de-teste1');
    await user.click(screen.getByRole('button', { name: 'Entrar' }));

    expect(await screen.findByRole('heading', { name: 'Confira e confirme' })).toBeInTheDocument();
    expect(localAtual()).toBe('/barbearias/1/agendar');
    expect(screen.getByRole('button', { name: 'Confirmar agendamento' })).toBeEnabled();
  });

  it('barbearia sem agenda online não permite agendar', async () => {
    server.use(http.get(`${API}/barbearias/1`, () => HttpResponse.json({ ...barbearia, agendavel: false, motivoIndisponibilidade: 'Sem horários cadastrados.' })));
    renderizarApp('/barbearias/1/agendar');
    expect(await screen.findByText('Sem horários cadastrados.')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Lucas Teste/ })).not.toBeInTheDocument();
  });
});
