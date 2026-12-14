import styles from './Table.module.css';

/**
 * Tabela administrativa. Em espaços estreitos, cada linha vira um cartão (o título da
 * coluna aparece ao lado do valor, via data-label).
 */
export function Table({ legenda, colunas, linhas, chave = (l) => l.id }) {
  return (
    <div className={styles.envoltorio}>
      <div className={styles.rolagem}>
        <table className={styles.tabela}>
          <caption className="sr-only">{legenda}</caption>
          <thead>
            <tr>
              {colunas.map((c) => (
                <th key={c.chave} scope="col" className={c.alinhar === 'direita' ? styles.direita : undefined}>{c.titulo}</th>
              ))}
            </tr>
          </thead>
          <tbody>
            {linhas.map((linha) => (
              <tr key={chave(linha)}>
                {colunas.map((c) => (
                  <td key={c.chave} data-label={c.titulo} className={c.alinhar === 'direita' ? styles.direita : undefined}>
                    <div className={styles.valor}>{c.render ? c.render(linha) : linha[c.chave]}</div>
                  </td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
