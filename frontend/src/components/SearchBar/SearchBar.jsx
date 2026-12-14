import { useState } from 'react';
import { Button } from '../Button/Button';
import styles from './SearchBar.module.css';

/** Busca principal da vitrine: nome da barbearia e cidade. */
export function SearchBar({ cidades = [], valoresIniciais = {}, aoBuscar, escuro = false }) {
  const [nome, setNome] = useState(valoresIniciais.nome ?? '');
  const [cidade, setCidade] = useState(valoresIniciais.cidade ?? '');

  function enviar(evento) {
    evento.preventDefault();
    aoBuscar({ nome: nome.trim(), cidade });
  }

  return (
    <form role="search" className={`${styles.busca} ${escuro ? styles.escuro : ''}`} onSubmit={enviar}>
      <label className={styles.campo}>
        <span className={styles.rotulo}>Barbearia</span>
        <input type="search" value={nome} onChange={(e) => setNome(e.target.value)} placeholder="Nome da barbearia" maxLength={120} />
      </label>
      <label className={styles.campo}>
        <span className={styles.rotulo}>Cidade</span>
        <select value={cidade} onChange={(e) => setCidade(e.target.value)}>
          <option value="">Todas as cidades</option>
          {cidades.map((c) => <option key={c} value={c}>{c}</option>)}
        </select>
      </label>
      <Button type="submit" className={styles.botao}>Buscar</Button>
    </form>
  );
}
