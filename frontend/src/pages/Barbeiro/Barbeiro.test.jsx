import { screen, within } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { agendamento, pagina, usuarios } from '../../test/fixtures';
import { API, server } from '../../test/server';
import { entrarComo, gravador, renderizarApp } from '../../test/utils';

describe('área do barbeiro', () => {
  it('linha do tempo do dia e conclusão de atendimento', async () => {
    entrarComo(usuarios.barbeiro);
    const status = gravador();
    let concluido = false;
    const atendimento = () => agendamento({
      status: concluido ? 'COMPLETED' : 'CONFIRMED',
      acoes: { podeCancelar: !concluido, podeReagendar: false, podeAtualizarStatus: !concluido },
    });
    server.use(
      http.get(`${API}/disponibilidade/agenda-dia`, () => HttpResponse.json({
        data: '2030-01-08', fechado: false, folga: false, abertura: '09:00:00', fechamento: '19:00:00',
        segmentos: [
          { inicio: '09:00:00', fim: '10:00:00', tipo: 'BLOQUEADO', atendimento: null, motivo: 'Médico' },
          { inicio: '10:00:00', fim: '10:30:00', tipo: 'OCUPADO', atendimento: { agendamentoId: 900, clienteNome: 'Ana Teste', clienteTelefone: '11900000001', servico: 'Corte', status: 'CONFIRMED' }, motivo: null },
          { inicio: '10:30:00', fim: '12:00:00', tipo: 'LIVRE', atendimento: null, motivo: null },
        ],
      })),
      http.get(`${API}/agendamentos`, () => HttpResponse.json(pagina([atendimento()]))),
      http.patch(`${API}/agendamentos/900/status`, async ({ request }) => {
        await status.registrar(request);
        concluido = true;
        return HttpResponse.json(atendimento());
      }),
    );
    const { user } = renderizarApp('/barbeiro/agenda');
    const linha = await screen.findByRole('list', { name: 'Linha do tempo do dia' });
    expect(within(linha).getByText('Bloqueado').closest('li')).toHaveTextContent('Médico');
    expect(within(linha).getByText(/Ana Teste · Corte · \(11\) 90000-0001 · Confirmado/)).toBeInTheDocument();

    await user.click(await screen.findByRole('button', { name: 'Concluir' }));
    await user.click(within(screen.getByRole('dialog', { name: 'Concluir atendimento' })).getByRole('button', { name: 'Concluir' }));
    expect(await screen.findByText('Concluído')).toBeInTheDocument();
    expect(status.chamadas[0].corpo).toEqual({ status: 'COMPLETED' });
  });

  it('perfil de barbeiro inativo mostra aviso sem chamar a API', async () => {
    entrarComo({ ...usuarios.barbeiro, perfisBarbeiro: [{ ...usuarios.barbeiro.perfisBarbeiro[0], ativo: false }] });
    renderizarApp('/barbeiro');
    expect(await screen.findByRole('heading', { name: 'Perfil de barbeiro inativo' })).toBeInTheDocument();
  });
});
