import styles from './Loading.module.css';

export function Loading({ texto = 'Carregando…', compacto = false }) {
  return (
    <div className={`${styles.loading} ${compacto ? styles.compacto : ''}`} role="status">
      <span className={styles.spinner} aria-hidden="true" />
      <span>{texto}</span>
    </div>
  );
}
