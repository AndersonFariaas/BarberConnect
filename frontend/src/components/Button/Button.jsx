import { Link } from 'react-router-dom';
import styles from './Button.module.css';

/**
 * Botão padrão. `para` transforma em link com aparência de botão.
 * Variantes: primario (dourado), secundario, perigo, fantasma, claro (sobre fundo escuro).
 */
export function Button({
  variante = 'primario', tamanho = 'md', carregando = false, bloco = false, para, type = 'button',
  className = '', children, disabled, ...resto
}) {
  const classes = [styles.botao, styles[variante], styles[tamanho], bloco ? styles.bloco : '', className].join(' ');
  if (para) {
    return (
      <Link to={para} className={classes} {...resto}>
        {children}
      </Link>
    );
  }
  return (
    <button type={type} className={classes} disabled={disabled || carregando} aria-busy={carregando || undefined} {...resto}>
      {carregando && <span className={styles.spinner} aria-hidden="true" />}
      {children}
    </button>
  );
}
