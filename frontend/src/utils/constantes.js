export const PERFIS = {
  CLIENTE: 'Cliente',
  BARBEIRO: 'Barbeiro',
  PROPRIETARIO: 'Proprietário',
  ADMIN: 'Administrador',
};

/** Página inicial de cada perfil depois do login. */
export const ROTA_INICIAL = {
  CLIENTE: '/cliente',
  BARBEIRO: '/barbeiro',
  PROPRIETARIO: '/proprietario',
  ADMIN: '/admin',
};

export const STATUS_AGENDAMENTO = {
  PENDING: 'Pendente',
  CONFIRMED: 'Confirmado',
  COMPLETED: 'Concluído',
  CANCELLED: 'Cancelado',
  NO_SHOW: 'Não compareceu',
};

export const STATUS_BARBEARIA = {
  ATIVA: 'Ativa',
  INATIVA: 'Inativa',
  SUSPENSA: 'Suspensa',
};

export const CANCELADO_POR = {
  CLIENTE: 'pelo cliente',
  BARBEIRO: 'pelo barbeiro',
  PROPRIETARIO: 'pela barbearia',
  ADMIN: 'pela administração',
  SISTEMA: 'pelo sistema',
};

/** 1 = segunda … 7 = domingo (ISO-8601, igual ao backend). */
export const DIAS_SEMANA = {
  1: 'Segunda-feira',
  2: 'Terça-feira',
  3: 'Quarta-feira',
  4: 'Quinta-feira',
  5: 'Sexta-feira',
  6: 'Sábado',
  7: 'Domingo',
};

export const UFS = [
  'AC', 'AL', 'AP', 'AM', 'BA', 'CE', 'DF', 'ES', 'GO', 'MA', 'MT', 'MS', 'MG', 'PA',
  'PB', 'PR', 'PE', 'PI', 'RJ', 'RN', 'RS', 'RO', 'RR', 'SC', 'SP', 'SE', 'TO',
];

export const IMAGEM_TIPOS = ['image/jpeg', 'image/png', 'image/webp'];
export const IMAGEM_TAMANHO_MAXIMO = 2 * 1024 * 1024;
export const LIMITE_HORIZONTE_DIAS = 60;
