import styles from './StatCard.module.css';

export function StatCard({ titulo, valor, descricao, destaque = false }) {
  return (
    <div className={`${styles.stat} ${destaque ? styles.destaque : ''}`}>
      <p className={styles.titulo}>{titulo}</p>
      <p className={styles.valor}>{valor ?? '—'}</p>
      {descricao && <p className={styles.descricao}>{descricao}</p>}
    </div>
  );
}
