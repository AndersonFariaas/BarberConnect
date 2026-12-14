import { screen, waitFor, within } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { agendamento, pagina, usuarios } from '../../test/fixtures';
import { API, server } from '../../test/server';
import { entrarComo, gravador, localAtual, renderizarApp } from '../../test/utils';

describe('área do cliente', () => {
  it('painel mostra o próximo atendimento e o limite', async () => {
    entrarComo(usuarios.cliente);
    server.use(http.get(`${API}/dashboard/cliente`, () => HttpResponse.json({
      proximoAgendamento: agendamento(), agendamentosFuturos: 2, limiteAgendamentosFuturos: 5, ultimosAtendimentos: [],
    })));
    renderizarApp('/cliente');
    expect(await screen.findByRole('heading', { name: 'Olá, Ana!' })).toBeInTheDocument();
    expect(await screen.findByText('Limite de 5 ao mesmo tempo')).toBeInTheDocument();
    expect(screen.getByRole('article', { name: /Agendamento de ter\.? 08\/01 às 10:00/ })).toBeInTheDocument();
  });

  it('cancela um agendamento com motivo opcional e recarrega a lista', async () => {
    entrarComo(usuarios.cliente);
    const cancelamento = gravador();
    let cancelado = false;
    server.use(
      http.get(`${API}/agendamentos`, () => HttpResponse.json(pagina(cancelado ? [] : [agendamento()]))),
      http.patch(`${API}/agendamentos/900/cancelar`, async ({ request }) => {
        await cancelamento.registrar(request);
        cancelado = true;
        return HttpResponse.json(agendamento({ status: 'CANCELLED' }));
      }),
    );
    const { user } = renderizarApp('/cliente/agendamentos');
    const item = await screen.findByRole('article', { name: /08\/01/ });
    expect(within(item).queryByRole('button', { name: 'Concluir' })).not.toBeInTheDocument();
    await user.click(within(item).getByRole('button', { name: 'Cancelar' }));
    const dialogo = screen.getByRole('dialog', { name: 'Cancelar agendamento' });
    await user.click(within(dialogo).getByRole('button', { name: 'Cancelar agendamento' }));

    expect(await screen.findByText('Nenhum horário marcado')).toBeInTheDocument();
    expect(cancelamento.chamadas[0].corpo).toEqual({});
    expect(screen.getByText('Agendamento cancelado.')).toBeInTheDocument();
  });

  it('aba de histórico consulta o período HISTORICO e fica na URL', async () => {
    entrarComo(usuarios.cliente);
    const periodos = [];
    server.use(http.get(`${API}/agendamentos`, ({ request }) => {
      periodos.push(new URL(request.url).searchParams.get('periodo'));
      return HttpResponse.json(pagina([]));
    }));
    const { user } = renderizarApp('/cliente/agendamentos');
    await user.click(await screen.findByRole('tab', { name: 'Histórico' }));
    expect(await screen.findByText('Sem histórico ainda')).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: 'Histórico' })).toHaveAttribute('aria-selected', 'true');
    await waitFor(() => expect(periodos).toEqual(['FUTUROS', 'HISTORICO']));
    expect(localAtual()).toBe('/cliente/agendamentos?periodo=HISTORICO');
  });
});
