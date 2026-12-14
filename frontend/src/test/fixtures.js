// Dados fictícios usados SOMENTE nos testes automatizados (API simulada com MSW).

export const usuarios = {
  cliente: {
    id: 10, nome: 'Ana Teste', email: 'ana@exemplo.test', telefone: '11900000001',
    role: 'CLIENTE', deveAlterarSenha: false, termosAceitos: true, perfisBarbeiro: [],
  },
  barbeiro: {
    id: 20, nome: 'Lucas Teste', email: 'lucas@exemplo.test', telefone: '11900000002',
    role: 'BARBEIRO', deveAlterarSenha: false, termosAceitos: true,
    perfisBarbeiro: [{ barbeiroId: 5, barbeariaId: 1, barbeariaNome: 'Barbearia Teste', ativo: true }],
  },
  proprietario: {
    id: 30, nome: 'Paula Teste', email: 'paula@exemplo.test', telefone: '11900000003',
    role: 'PROPRIETARIO', deveAlterarSenha: false, termosAceitos: true, perfisBarbeiro: [],
  },
  admin: {
    id: 40, nome: 'Admin Teste', email: 'admin@exemplo.test', telefone: null,
    role: 'ADMIN', deveAlterarSenha: false, termosAceitos: true, perfisBarbeiro: [],
  },
};

export function pagina(conteudo, extra = {}) {
  return { conteudo, pagina: 0, tamanho: 20, totalElementos: conteudo.length, totalPaginas: 1, ...extra };
}

export const endereco = {
  endereco: 'Rua das Flores', numero: '10', complemento: null, bairro: 'Centro',
  cidade: 'São Paulo', estado: 'SP', cep: '01001000',
};

export const servicos = [
  { id: 100, barbeariaId: 1, nome: 'Corte', descricao: 'Corte na tesoura.', preco: 50, duracaoMinutos: 30, ativo: true },
  { id: 101, barbeariaId: 1, nome: 'Barba', descricao: null, preco: 35, duracaoMinutos: 30, ativo: true },
];

export const horarios = [1, 2, 3, 4, 5, 6].map((dia) => ({
  id: dia, barbeariaId: 1, diaSemana: dia, horaAbertura: '09:00:00', horaFechamento: '19:00:00',
  intervaloInicio: '12:00:00', intervaloFim: '13:00:00', ativo: true,
}));

export const barbeiros = [
  {
    id: 5, barbeariaId: 1, nome: 'Lucas Teste', descricao: 'Especialista em degradê.', especialidade: 'Degradê',
    ativo: true, proprietario: false, servicos: [{ id: 100, nome: 'Corte', ativo: true }, { id: 101, nome: 'Barba', ativo: true }],
  },
];

export const barbearia = {
  id: 1, nome: 'Barbearia Teste', descricao: 'Cortes clássicos.', telefone: '1130000000', email: 'contato@exemplo.test',
  endereco, imagem: null, status: 'ATIVA', agendavel: true, motivoIndisponibilidade: null,
  horarios, servicos, barbeiros, dataCriacao: '2030-01-01T12:00:00Z',
};

export const resumoBarbearia = {
  id: 1, nome: 'Barbearia Teste', descricao: 'Cortes clássicos.', telefone: '1130000000', email: null,
  endereco, imagem: null, status: 'ATIVA', agendavel: true, horarios,
  servicos: ['Barba', 'Corte'], barbeiros: ['Lucas Teste'], dataCriacao: '2030-01-01T12:00:00Z',
};

export function agendamento(extra = {}) {
  return {
    id: 900, data: '2030-01-08', horarioInicio: '10:00:00', horarioFim: '10:30:00', status: 'CONFIRMED',
    preco: 50, duracaoMinutos: 30, observacao: null,
    barbearia: { id: 1, nome: 'Barbearia Teste', endereco: 'Rua das Flores, 10', bairro: 'Centro', cidade: 'São Paulo', telefone: '1130000000' },
    barbeiro: { id: 5, nome: 'Lucas Teste' },
    servico: { id: 100, nome: 'Corte' },
    cliente: { id: 10, nome: 'Ana Teste', telefone: '11900000001' },
    cancelamento: null,
    acoes: { podeCancelar: true, podeReagendar: true, podeAtualizarStatus: false },
    dataCriacao: '2030-01-01T12:00:00Z',
    ...extra,
  };
}

/** Erro no formato ProblemDetail (RFC 9457) do backend. */
export function problema(status, detail, extra = {}) {
  return { type: 'about:blank', title: 'Erro', status, detail, ...extra };
}
