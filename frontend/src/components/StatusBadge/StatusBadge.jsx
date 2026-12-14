import { STATUS_AGENDAMENTO, STATUS_BARBEARIA } from '../../utils/constantes';
import styles from './StatusBadge.module.css';

const CORES = {
  PENDING: 'aviso', CONFIRMED: 'info', COMPLETED: 'sucesso', CANCELLED: 'neutro', NO_SHOW: 'erro',
  ATIVA: 'sucesso', INATIVA: 'neutro', SUSPENSA: 'erro', true: 'sucesso', false: 'neutro',
};

/** Status sempre com texto (nunca só cor). */
export function StatusBadge({ status, tipo = 'agendamento', rotulo }) {
  const texto = rotulo
    ?? (tipo === 'barbearia' ? STATUS_BARBEARIA[status] : tipo === 'ativo' ? (status ? 'Ativo' : 'Inativo') : STATUS_AGENDAMENTO[status])
    ?? String(status);
  return <span className={`${styles.badge} ${styles[CORES[status]] ?? styles.neutro}`}>{texto}</span>;
}
