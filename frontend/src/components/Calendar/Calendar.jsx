import { dataPorExtenso, diaDaSemana, diasDoMes, mesPorExtenso } from '../../utils/formatadores';
import styles from './Calendar.module.css';

const SEMANA = ['Dom', 'Seg', 'Ter', 'Qua', 'Qui', 'Sex', 'Sáb'];

/**
 * Calendário mensal. Só os dias em `disponiveis` podem ser escolhidos.
 * `mes` no formato AAAA-MM; datas no formato AAAA-MM-DD.
 */
export function Calendar({ mes, disponiveis = [], selecionado, aoSelecionar, aoMudarMes, podeVoltar = true, podeAvancar = true, carregando = false }) {
  const livres = new Set(disponiveis);
  const dias = diasDoMes(mes);
  const vazios = diaDaSemana(dias[0]);

  return (
    <div className={styles.calendario}>
      <div className={styles.topo}>
        <button type="button" className={styles.navegar} onClick={() => aoMudarMes(-1)} disabled={!podeVoltar} aria-label="Mês anterior">‹</button>
        <h3 className={styles.mes} aria-live="polite">{mesPorExtenso(mes)}</h3>
        <button type="button" className={styles.navegar} onClick={() => aoMudarMes(1)} disabled={!podeAvancar} aria-label="Próximo mês">›</button>
      </div>
      <div className={styles.grade} role="group" aria-label={`Dias de ${mesPorExtenso(mes)}`} aria-busy={carregando}>
        {SEMANA.map((d) => <span key={d} className={styles.semana} aria-hidden="true">{d}</span>)}
        {Array.from({ length: vazios }, (_, i) => <span key={`v${i}`} aria-hidden="true" />)}
        {dias.map((dia) => {
          const livre = livres.has(dia);
          const escolhido = dia === selecionado;
          return (
            <button
              key={dia}
              type="button"
              className={`${styles.dia} ${livre ? styles.livre : ''} ${escolhido ? styles.escolhido : ''}`}
              disabled={!livre || carregando}
              aria-pressed={escolhido}
              aria-label={`${dataPorExtenso(dia)}${livre ? '' : ', sem horários'}`}
              onClick={() => aoSelecionar(dia)}
            >
              {Number(dia.slice(8))}
            </button>
          );
        })}
      </div>
    </div>
  );
}
