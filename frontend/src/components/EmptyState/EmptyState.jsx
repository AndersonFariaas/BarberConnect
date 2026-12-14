import styles from './EmptyState.module.css';

/**
 * Estado vazio. Quando ocupa a página inteira (404, acesso negado…), use `nivel={1}`
 * para que o título seja o h1 da página.
 */
export function EmptyState({ titulo, descricao, acao, nivel }) {
  const Titulo = nivel ? `h${nivel}` : 'p';
  return (
    <div className={styles.vazio}>
      <span className={styles.icone} aria-hidden="true">✂</span>
      <Titulo className={styles.titulo}>{titulo}</Titulo>
      {descricao && <p className={styles.descricao}>{descricao}</p>}
      {acao && <div className={styles.acao}>{acao}</div>}
    </div>
  );
}
