import { Button } from '../Button/Button';
import styles from './Pagination.module.css';

/** Paginação simples. `pagina` começa em 0, como na API. */
export function Pagination({ pagina, totalPaginas, aoMudar }) {
  if (!totalPaginas || totalPaginas <= 1) return null;
  return (
    <nav className={styles.paginacao} aria-label="Paginação">
      <Button variante="secundario" tamanho="sm" disabled={pagina <= 0} onClick={() => aoMudar(pagina - 1)}>
        ← Anterior
      </Button>
      <span aria-current="page">Página {pagina + 1} de {totalPaginas}</span>
      <Button variante="secundario" tamanho="sm" disabled={pagina >= totalPaginas - 1} onClick={() => aoMudar(pagina + 1)}>
        Próxima →
      </Button>
    </nav>
  );
}
