import { STATUS_AGENDAMENTO } from '../../utils/constantes';
import { hora, telefone } from '../../utils/formatadores';
import styles from './LinhaDoTempo.module.css';

const ROTULOS = { LIVRE: 'Livre', OCUPADO: 'Atendimento', BLOQUEADO: 'Bloqueado', INTERVALO: 'Intervalo' };

/** Linha do tempo do dia do barbeiro: livre, ocupado, bloqueado e intervalo (sempre com texto). */
export function LinhaDoTempo({ agenda }) {
  if (agenda.fechado) return <p className="texto-secundario">A barbearia não abre neste dia.</p>;
  return (
    <ol className={styles.linha} aria-label="Linha do tempo do dia">
      {agenda.segmentos.map((s) => (
        <li key={`${s.inicio}-${s.tipo}`} className={`${styles.segmento} ${styles[s.tipo]}`}>
          <span className={styles.horario}>{hora(s.inicio)}–{hora(s.fim)}</span>
          <span className={styles.tipo}>{ROTULOS[s.tipo]}</span>
          <span className={styles.detalhe}>
            {s.atendimento
              ? `${s.atendimento.clienteNome} · ${s.atendimento.servico}${s.atendimento.clienteTelefone ? ` · ${telefone(s.atendimento.clienteTelefone)}` : ''} · ${STATUS_AGENDAMENTO[s.atendimento.status]}`
              : s.motivo ?? ''}
          </span>
        </li>
      ))}
    </ol>
  );
}
