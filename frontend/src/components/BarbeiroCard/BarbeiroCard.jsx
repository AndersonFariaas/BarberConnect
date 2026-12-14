import styles from './BarbeiroCard.module.css';

function iniciais(nome) {
  return nome.split(/\s+/).filter(Boolean).slice(0, 2).map((p) => p[0].toUpperCase()).join('');
}

/** Cartão de profissional. Com `aoSelecionar`, vira uma opção do agendamento. */
export function BarbeiroCard({ barbeiro, selecionado = false, aoSelecionar }) {
  const servicos = (barbeiro.servicos ?? []).filter((s) => s.ativo !== false);
  const conteudo = (
    <>
      <span className={styles.avatar} aria-hidden="true">{iniciais(barbeiro.nome)}</span>
      <span className={styles.texto}>
        <span className={styles.nome}>{barbeiro.nome}</span>
        {barbeiro.especialidade && <span className={styles.especialidade}>{barbeiro.especialidade}</span>}
        {barbeiro.descricao && <span className={styles.descricao}>{barbeiro.descricao}</span>}
        {servicos.length > 0 && (
          <span className={styles.servicos}>{servicos.map((s) => s.nome).join(' · ')}</span>
        )}
      </span>
    </>
  );
  if (aoSelecionar) {
    return (
      <button type="button" className={`${styles.card} ${styles.opcao} ${selecionado ? styles.escolhido : ''}`} aria-pressed={selecionado} onClick={aoSelecionar}>
        {conteudo}
      </button>
    );
  }
  return <article className={styles.card}>{conteudo}</article>;
}
