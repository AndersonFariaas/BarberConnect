import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { useState } from 'react';
import { MemoryRouter } from 'react-router-dom';
import { Button } from './Button/Button';
import { Calendar } from './Calendar/Calendar';
import { ConfirmDialog } from './ConfirmDialog/ConfirmDialog';
import { ErrorBoundary } from './ErrorBoundary/ErrorBoundary';
import { Checkbox, Input, Select } from './FormField/FormField';
import { ImageUpload } from './ImageUpload/ImageUpload';
import { Modal } from './Modal/Modal';
import { Pagination } from './Pagination/Pagination';
import { StatusBadge } from './StatusBadge/StatusBadge';
import { Stepper } from './Stepper/Stepper';
import { Table } from './Table/Table';
import { TimeSlotPicker } from './TimeSlotPicker/TimeSlotPicker';

describe('Button', () => {
  it('fica desabilitado e ocupado enquanto carrega', () => {
    render(<Button carregando>Salvar</Button>);
    const botao = screen.getByRole('button', { name: 'Salvar' });
    expect(botao).toBeDisabled();
    expect(botao).toHaveAttribute('aria-busy', 'true');
  });

  it('vira link com "para"', () => {
    render(<MemoryRouter><Button para="/barbearias">Ver</Button></MemoryRouter>);
    expect(screen.getByRole('link', { name: 'Ver' })).toHaveAttribute('href', '/barbearias');
  });
});

describe('FormField', () => {
  it('associa rótulo, dica e erro ao campo', () => {
    render(<Input rotulo="E-mail" dica="Use o e-mail de acesso." erro="Informe um e-mail válido." obrigatorio />);
    const campo = screen.getByLabelText(/E-mail/);
    expect(campo).toHaveAttribute('aria-invalid', 'true');
    expect(campo).toHaveAccessibleDescription('Informe um e-mail válido.');
  });

  it('Select com opção vazia e Checkbox clicável pelo rótulo', async () => {
    const user = userEvent.setup();
    render(
      <>
        <Select rotulo="Cidade" vazio="Todas" opcoes={[{ valor: 'SP', rotulo: 'São Paulo' }]} defaultValue="" />
        <Checkbox rotulo="Aceito" />
      </>,
    );
    expect(screen.getByRole('option', { name: 'Todas' })).toBeInTheDocument();
    await user.click(screen.getByText('Aceito'));
    expect(screen.getByRole('checkbox', { name: 'Aceito' })).toBeChecked();
  });
});

describe('Modal', () => {
  function Exemplo() {
    const [aberto, setAberto] = useState(false);
    return (
      <>
        <button type="button" onClick={() => setAberto(true)}>Abrir</button>
        <Modal aberto={aberto} titulo="Título do modal" aoFechar={() => setAberto(false)}>
          <input aria-label="Primeiro" />
          <button type="button">Último</button>
        </Modal>
      </>
    );
  }

  it('tem nome acessível, foca o conteúdo, fecha com Esc e devolve o foco', async () => {
    const user = userEvent.setup();
    render(<Exemplo />);
    await user.click(screen.getByRole('button', { name: 'Abrir' }));
    const dialogo = screen.getByRole('dialog', { name: 'Título do modal' });
    expect(dialogo).toHaveAttribute('aria-modal', 'true');
    expect(screen.getByRole('button', { name: 'Fechar' })).toHaveFocus();
    await user.keyboard('{Escape}');
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Abrir' })).toHaveFocus();
  });

  it('prende o Tab dentro do diálogo', async () => {
    const user = userEvent.setup();
    render(<Exemplo />);
    await user.click(screen.getByRole('button', { name: 'Abrir' }));
    screen.getByRole('button', { name: 'Último' }).focus();
    await user.tab();
    expect(screen.getByRole('button', { name: 'Fechar' })).toHaveFocus();
  });
});

describe('ConfirmDialog', () => {
  it('exige motivo quando obrigatório e mostra o erro da operação', async () => {
    const user = userEvent.setup();
    const aoConfirmar = vi.fn().mockRejectedValueOnce({ mensagem: 'Prazo expirado.' }).mockResolvedValueOnce();
    render(
      <ConfirmDialog aberto titulo="Cancelar" mensagem="Tem certeza?" pedirMotivo motivoObrigatorio aoConfirmar={aoConfirmar} aoCancelar={() => {}} textoConfirmar="Confirmar" />,
    );
    await user.click(screen.getByRole('button', { name: 'Confirmar' }));
    expect(screen.getByText('Informe o motivo.')).toBeInTheDocument();
    expect(aoConfirmar).not.toHaveBeenCalled();

    await user.type(screen.getByLabelText(/Motivo/), '  Imprevisto  ');
    await user.click(screen.getByRole('button', { name: 'Confirmar' }));
    expect(await screen.findByText('Prazo expirado.')).toBeInTheDocument();
    expect(aoConfirmar).toHaveBeenCalledWith('Imprevisto');
  });
});

describe('Pagination', () => {
  it('some com uma página e navega entre páginas', async () => {
    const user = userEvent.setup();
    const aoMudar = vi.fn();
    const { rerender } = render(<Pagination pagina={0} totalPaginas={1} aoMudar={aoMudar} />);
    expect(screen.queryByRole('navigation')).not.toBeInTheDocument();
    rerender(<Pagination pagina={0} totalPaginas={3} aoMudar={aoMudar} />);
    expect(screen.getByText('Página 1 de 3')).toHaveAttribute('aria-current', 'page');
    expect(screen.getByRole('button', { name: /Anterior/ })).toBeDisabled();
    await user.click(screen.getByRole('button', { name: /Próxima/ }));
    expect(aoMudar).toHaveBeenCalledWith(1);
  });
});

describe('StatusBadge e Stepper', () => {
  it('status sempre em texto', () => {
    render(<><StatusBadge status="NO_SHOW" /><StatusBadge status="SUSPENSA" tipo="barbearia" /><StatusBadge status={false} tipo="ativo" /></>);
    expect(screen.getByText('Não compareceu')).toBeInTheDocument();
    expect(screen.getByText('Suspensa')).toBeInTheDocument();
    expect(screen.getByText('Inativo')).toBeInTheDocument();
  });

  it('marca a etapa atual e as concluídas', () => {
    render(<Stepper etapas={['Um', 'Dois', 'Três']} atual={1} />);
    expect(screen.getByText('Dois').closest('li')).toHaveAttribute('aria-current', 'step');
    expect(screen.getByText('(concluída)')).toBeInTheDocument();
  });
});

describe('Calendar', () => {
  it('só permite escolher os dias disponíveis', async () => {
    const user = userEvent.setup();
    const aoSelecionar = vi.fn();
    render(
      <Calendar mes="2030-01" disponiveis={['2030-01-08', '2030-01-09']} selecionado="2030-01-09"
        aoSelecionar={aoSelecionar} aoMudarMes={() => {}} podeVoltar={false} />,
    );
    expect(screen.getByRole('heading', { name: 'janeiro de 2030' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'segunda-feira, 7 de janeiro, sem horários' })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'quarta-feira, 9 de janeiro' })).toHaveAttribute('aria-pressed', 'true');
    expect(screen.getByRole('button', { name: 'Mês anterior' })).toBeDisabled();
    await user.click(screen.getByRole('button', { name: 'terça-feira, 8 de janeiro' }));
    expect(aoSelecionar).toHaveBeenCalledWith('2030-01-08');
  });
});

describe('TimeSlotPicker', () => {
  it('agrupa por período e indica o horário escolhido', async () => {
    const user = userEvent.setup();
    const aoSelecionar = vi.fn();
    render(<TimeSlotPicker horarios={['09:00', '13:30', '18:00']} selecionado="13:30" aoSelecionar={aoSelecionar} />);
    expect(screen.getByRole('group', { name: 'Manhã' })).toBeInTheDocument();
    expect(screen.getByRole('group', { name: 'Noite' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: '13:30' })).toHaveAttribute('aria-pressed', 'true');
    await user.click(screen.getByRole('button', { name: '09:00' }));
    expect(aoSelecionar).toHaveBeenCalledWith('09:00');
  });
});

describe('Table', () => {
  it('tem legenda e rótulo de coluna em cada célula', () => {
    render(<Table legenda="Serviços" linhas={[{ id: 1, nome: 'Corte' }]} colunas={[{ chave: 'nome', titulo: 'Nome' }]} />);
    expect(screen.getByRole('table', { name: 'Serviços' })).toBeInTheDocument();
    expect(screen.getByRole('cell', { name: 'Corte' })).toHaveAttribute('data-label', 'Nome');
  });
});

describe('ImageUpload', () => {
  it('recusa tipo e tamanho inválidos antes de enviar', async () => {
    const user = userEvent.setup({ applyAccept: false });
    const aoEnviar = vi.fn();
    render(<ImageUpload imagemAtual="/x.png" aoEnviar={aoEnviar} />);
    const campo = screen.getByLabelText('Imagem de apresentação');

    await user.upload(campo, new File(['x'], 'doc.pdf', { type: 'application/pdf' }));
    expect(screen.getByRole('alert')).toHaveTextContent('JPG, PNG ou WebP');

    const grande = new File([new Uint8Array(2 * 1024 * 1024 + 1)], 'grande.png', { type: 'image/png' });
    await user.upload(campo, grande);
    expect(screen.getByRole('alert')).toHaveTextContent('2 MB');
    expect(screen.getByRole('button', { name: 'Enviar imagem' })).toBeDisabled();

    await user.upload(campo, new File(['ok'], 'foto.png', { type: 'image/png' }));
    await user.click(screen.getByRole('button', { name: 'Enviar imagem' }));
    await waitFor(() => expect(aoEnviar).toHaveBeenCalledWith(expect.objectContaining({ name: 'foto.png' })));
  });
});

describe('ErrorBoundary', () => {
  it('mostra uma mensagem em vez da tela em branco', () => {
    vi.spyOn(console, 'error').mockImplementation(() => {});
    function Quebra() {
      throw new Error('falha');
    }
    render(<MemoryRouter><ErrorBoundary local="/"><Quebra /></ErrorBoundary></MemoryRouter>);
    expect(screen.getByRole('alert')).toHaveTextContent('Algo deu errado nesta página');
  });
});
