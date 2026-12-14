import { screen, waitFor } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { barbearia, pagina, resumoBarbearia } from '../../test/fixtures';
import { API, server } from '../../test/server';
import { localAtual, renderizarApp } from '../../test/utils';

const filtros = {
  cidades: ['Rio de Janeiro', 'São Paulo'],
  bairros: [{ cidade: 'São Paulo', bairro: 'Centro' }, { cidade: 'Rio de Janeiro', bairro: 'Laranjeiras' }],
  servicos: ['Barba', 'Corte'],
};

describe('pesquisa de barbearias', () => {
  it('usa os filtros da URL, atualiza a URL e mostra o vazio', async () => {
    const buscas = [];
    server.use(
      http.get(`${API}/barbearias/filtros`, () => HttpResponse.json(filtros)),
      http.get(`${API}/barbearias`, ({ request }) => {
        const params = new URL(request.url).searchParams;
        buscas.push(Object.fromEntries(params));
        return HttpResponse.json(params.get('servico') === 'Barba' ? pagina([]) : pagina([resumoBarbearia]));
      }),
    );
    const { user } = renderizarApp('/barbearias?cidade=S%C3%A3o+Paulo');
    expect(await screen.findByText('1 barbearia encontrada')).toBeInTheDocument();
    expect(buscas[0]).toMatchObject({ cidade: 'São Paulo', page: '0', size: '12' });

    // bairros ficam restritos à cidade escolhida
    const bairro = screen.getByRole('combobox', { name: 'Bairro' });
    expect(await screen.findByRole('option', { name: 'Centro' })).toBeInTheDocument();
    expect(screen.queryByRole('option', { name: /Laranjeiras/ })).not.toBeInTheDocument();

    await user.selectOptions(screen.getByRole('combobox', { name: 'Serviço' }), 'Barba');
    await waitFor(() => expect(localAtual()).toBe('/barbearias?cidade=S%C3%A3o+Paulo&servico=Barba'));
    expect(await screen.findByText('Nenhuma barbearia encontrada')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Limpar filtros' }));
    await waitFor(() => expect(localAtual()).toBe('/barbearias'));
    expect(bairro).toBeInTheDocument();
  });

  it('busca por nome com espera (debounce) e mostra erro com nova tentativa', async () => {
    let falhar = true;
    server.use(
      http.get(`${API}/barbearias/filtros`, () => HttpResponse.json(filtros)),
      http.get(`${API}/barbearias`, () => (falhar
        ? HttpResponse.json({ status: 500, detail: 'stack trace' }, { status: 500 })
        : HttpResponse.json(pagina([resumoBarbearia])))),
    );
    const { user } = renderizarApp('/barbearias');
    expect(await screen.findByText(/erro inesperado/)).toBeInTheDocument();
    expect(screen.queryByText('stack trace')).not.toBeInTheDocument();
    falhar = false;
    await user.type(screen.getByRole('searchbox', { name: 'Nome' }), 'Teste');
    await waitFor(() => expect(localAtual()).toBe('/barbearias?nome=Teste'));
    expect(await screen.findByRole('link', { name: 'Barbearia Teste' })).toBeInTheDocument();
  });
});

describe('página da barbearia', () => {
  it('mostra serviços, equipe, horários e o botão de agendar', async () => {
    server.use(http.get(`${API}/barbearias/1`, () => HttpResponse.json(barbearia)));
    renderizarApp('/barbearias/1');
    expect(await screen.findByRole('heading', { level: 1, name: 'Barbearia Teste' })).toBeInTheDocument();
    expect(screen.getByText('Corte na tesoura.')).toBeInTheDocument();
    expect(screen.getByText('Degradê')).toBeInTheDocument();
    expect(screen.getByText('Domingo').nextSibling).toHaveTextContent('Fechado');
    expect(screen.getByRole('link', { name: 'Agendar horário' })).toHaveAttribute('href', '/barbearias/1/agendar');
    await waitFor(() => expect(document.title).toBe('Barbearia Teste · BarberConnect'));
  });

  it('barbearia inexistente mostra 404 amigável', async () => {
    server.use(http.get(`${API}/barbearias/99`, () => HttpResponse.json({ status: 404, detail: 'Não encontrada' }, { status: 404 })));
    renderizarApp('/barbearias/99');
    expect(await screen.findByRole('heading', { name: 'Barbearia não encontrada' })).toBeInTheDocument();
  });
});
