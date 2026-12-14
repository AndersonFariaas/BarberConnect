import { matchPath } from 'react-router-dom';

// Título da aba por rota (WCAG 2.4.2). A primeira correspondência vence.
const TITULOS = [
  ['/', 'Agende seu horário na barbearia'],
  ['/barbearias', 'Encontre uma barbearia'],
  ['/barbearias/:id', 'Barbearia'],
  ['/barbearias/:id/agendar', 'Agendar horário'],
  ['/login', 'Entrar'],
  ['/cadastro', 'Criar conta'],
  ['/alterar-senha', 'Alterar senha'],
  ['/perfil', 'Meu perfil'],
  ['/termos', 'Termos de Uso'],
  ['/privacidade', 'Política de Privacidade'],
  ['/acesso-negado', 'Acesso negado'],
  ['/cliente', 'Meu painel'],
  ['/cliente/agendamentos', 'Meus agendamentos'],
  ['/barbeiro', 'Painel do barbeiro'],
  ['/barbeiro/agenda', 'Minha agenda'],
  ['/barbeiro/disponibilidade', 'Bloqueios e folgas'],
  ['/proprietario', 'Painel da barbearia'],
  ['/proprietario/agenda', 'Agenda da barbearia'],
  ['/proprietario/barbearias', 'Minhas barbearias'],
  ['/proprietario/barbeiros', 'Barbeiros'],
  ['/proprietario/servicos', 'Serviços'],
  ['/proprietario/horarios', 'Horário de funcionamento'],
  ['/proprietario/bloqueios', 'Bloqueios e folgas'],
  ['/admin', 'Administração'],
  ['/admin/usuarios', 'Usuários'],
  ['/admin/barbearias', 'Barbearias'],
];

export function tituloDaRota(pathname) {
  const achado = TITULOS.find(([padrao]) => matchPath(padrao, pathname));
  return `${achado ? achado[1] : 'Página não encontrada'} · BarberConnect`;
}
