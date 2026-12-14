import styles from './TimeSlotPicker.module.css';

const PERIODOS = [
  ['Manhã', (h) => h < 12],
  ['Tarde', (h) => h >= 12 && h < 18],
  ['Noite', (h) => h >= 18],
];

/** Grade de horários livres, agrupada por período e navegável pelo teclado (Tab). */
export function TimeSlotPicker({ horarios, selecionado, aoSelecionar }) {
  return (
    <div className={styles.periodos}>
      {PERIODOS.map(([nome, pertence]) => {
        const lista = horarios.filter((h) => pertence(Number(h.slice(0, 2))));
        if (!lista.length) return null;
        return (
          <fieldset key={nome} className={styles.periodo}>
            <legend>{nome}</legend>
            <div className={styles.grade}>
              {lista.map((h) => (
                <button
                  key={h}
                  type="button"
                  className={`${styles.horario} ${h === selecionado ? styles.escolhido : ''}`}
                  aria-pressed={h === selecionado}
                  onClick={() => aoSelecionar(h)}
                >
                  {h}
                </button>
              ))}
            </div>
          </fieldset>
        );
      })}
    </div>
  );
}
