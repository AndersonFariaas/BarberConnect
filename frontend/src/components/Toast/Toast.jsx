import styles from './Toast.module.css';

/** Notificações globais (ToastProvider). Ficam numa região viva, lida por leitores de tela. */
export function Toast({ toasts, aoFechar }) {
  return (
    <div className={styles.regiao} aria-live="polite">
      {toasts.map((t) => (
        <div key={t.id} className={`${styles.toast} ${styles[t.tipo]}`} role={t.tipo === 'erro' ? 'alert' : 'status'}>
          <p>{t.mensagem}</p>
          <button type="button" onClick={() => aoFechar(t.id)} aria-label="Fechar notificação">×</button>
        </div>
      ))}
    </div>
  );
}
