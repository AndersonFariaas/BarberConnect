import styles from './Alert.module.css';

const ICONES = { sucesso: '✓', erro: '!', aviso: '!', info: 'i' };

/** Mensagem dentro da página. Erros usam role="alert" (lidos imediatamente). */
export function Alert({ tipo = 'info', titulo, children, acao }) {
  return (
    <div className={`${styles.alerta} ${styles[tipo]}`} role={tipo === 'erro' ? 'alert' : 'status'}>
      <span className={styles.icone} aria-hidden="true">{ICONES[tipo]}</span>
      <div className={styles.texto}>
        {titulo && <strong>{titulo}</strong>}
        {children && <div>{children}</div>}
      </div>
      {acao}
    </div>
  );
}
