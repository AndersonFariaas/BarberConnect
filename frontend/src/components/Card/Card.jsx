import styles from './Card.module.css';

export function Card({ as: Tag = 'section', titulo, acoes, children, className = '' }) {
  return (
    <Tag className={`${styles.card} ${className}`}>
      {(titulo || acoes) && (
        <header className={styles.cabecalho}>
          {titulo && <h2 className={styles.titulo}>{titulo}</h2>}
          {acoes}
        </header>
      )}
      {children}
    </Tag>
  );
}
