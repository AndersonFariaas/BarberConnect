import styles from './Stepper.module.css';

/** Etapas do agendamento. A etapa atual é anunciada com aria-current="step". */
export function Stepper({ etapas, atual }) {
  return (
    <ol className={styles.etapas} aria-label="Etapas do agendamento">
      {etapas.map((etapa, i) => {
        const estado = i < atual ? styles.feita : i === atual ? styles.atual : '';
        return (
          <li key={etapa} className={`${styles.etapa} ${estado}`} aria-current={i === atual ? 'step' : undefined}>
            <span className={styles.numero} aria-hidden="true">{i < atual ? '✓' : i + 1}</span>
            <span className={styles.rotulo}>{etapa}</span>
            {i < atual && <span className="sr-only"> (concluída)</span>}
          </li>
        );
      })}
    </ol>
  );
}
