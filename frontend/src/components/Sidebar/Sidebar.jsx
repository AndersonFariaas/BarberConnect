import { NavLink } from 'react-router-dom';
import { PERFIS } from '../../utils/constantes';
import styles from './Sidebar.module.css';

const MENUS = {
  CLIENTE: [
    ['/cliente', 'Início', true],
    ['/barbearias', 'Agendar horário'],
    ['/cliente/agendamentos', 'Meus agendamentos'],
  ],
  BARBEIRO: [
    ['/barbeiro', 'Início', true],
    ['/barbeiro/agenda', 'Minha agenda'],
    ['/barbeiro/disponibilidade', 'Bloqueios e folgas'],
  ],
  PROPRIETARIO: [
    ['/proprietario', 'Início', true],
    ['/proprietario/agenda', 'Agenda'],
    ['/proprietario/barbearias', 'Barbearias'],
    ['/proprietario/barbeiros', 'Barbeiros'],
    ['/proprietario/servicos', 'Serviços'],
    ['/proprietario/horarios', 'Horários'],
    ['/proprietario/bloqueios', 'Bloqueios e folgas'],
  ],
  ADMIN: [
    ['/admin', 'Início', true],
    ['/admin/usuarios', 'Usuários'],
    ['/admin/barbearias', 'Barbearias'],
  ],
};

/** Navegação das áreas logadas. No celular vira uma faixa rolável horizontal. */
export function Sidebar({ role }) {
  const itens = [...(MENUS[role] ?? []), ['/perfil', 'Meu perfil']];
  return (
    <nav className={styles.sidebar} aria-label={`Área do ${PERFIS[role]?.toLowerCase() ?? 'usuário'}`}>
      <p className={styles.titulo}>{PERFIS[role]}</p>
      <ul className={styles.lista}>
        {itens.map(([para, rotulo, exato]) => (
          <li key={para}>
            <NavLink to={para} end={exato} className={({ isActive }) => `${styles.item} ${isActive ? styles.ativo : ''}`}>
              {rotulo}
            </NavLink>
          </li>
        ))}
      </ul>
    </nav>
  );
}
