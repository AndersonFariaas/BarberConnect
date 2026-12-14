import { useEffect, useId, useRef } from 'react';
import { createPortal } from 'react-dom';
import styles from './Modal.module.css';

const FOCAVEIS = 'a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])';

/** Diálogo acessível: foco preso dentro dele, Esc fecha e o foco volta para quem o abriu. */
export function Modal({ aberto, titulo, aoFechar, children, rodape, largura = 'md' }) {
  const tituloId = useId();
  const caixa = useRef(null);
  const aoFecharAtual = useRef(aoFechar);

  useEffect(() => {
    aoFecharAtual.current = aoFechar;
  });

  useEffect(() => {
    if (!aberto) return undefined;
    const anterior = document.activeElement;
    const overflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    const primeiro = caixa.current?.querySelector('[data-autofocus]') ?? caixa.current?.querySelector(FOCAVEIS);
    (primeiro ?? caixa.current)?.focus();

    function teclado(evento) {
      if (evento.key === 'Escape') {
        evento.stopPropagation();
        aoFecharAtual.current?.();
      } else if (evento.key === 'Tab' && caixa.current) {
        const itens = [...caixa.current.querySelectorAll(FOCAVEIS)];
        if (!itens.length) return;
        const [inicio, fim] = [itens[0], itens[itens.length - 1]];
        if (evento.shiftKey && document.activeElement === inicio) {
          evento.preventDefault();
          fim.focus();
        } else if (!evento.shiftKey && document.activeElement === fim) {
          evento.preventDefault();
          inicio.focus();
        }
      }
    }
    document.addEventListener('keydown', teclado);
    return () => {
      document.removeEventListener('keydown', teclado);
      document.body.style.overflow = overflow;
      anterior?.focus?.();
    };
  }, [aberto]);

  if (!aberto) return null;
  return createPortal(
    <div className={styles.fundo} onMouseDown={(e) => e.target === e.currentTarget && aoFechar?.()}>
      <div ref={caixa} role="dialog" aria-modal="true" aria-labelledby={tituloId} tabIndex={-1} className={`${styles.caixa} ${styles[largura]}`}>
        <header className={styles.cabecalho}>
          <h2 id={tituloId}>{titulo}</h2>
          <button type="button" className={styles.fechar} onClick={aoFechar} aria-label="Fechar">×</button>
        </header>
        <div className={styles.corpo}>{children}</div>
        {rodape && <footer className={styles.rodape}>{rodape}</footer>}
      </div>
    </div>,
    document.body,
  );
}
