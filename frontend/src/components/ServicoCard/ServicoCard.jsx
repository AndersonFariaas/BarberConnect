import { duracao, moeda } from '../../utils/formatadores';
import styles from './ServicoCard.module.css';

/** Serviço com preço e duração. Com `aoSelecionar`, vira uma opção do agendamento. */
export function ServicoCard({ servico, selecionado = false, aoSelecionar }) {
  const conteudo = (
    <>
      <span className={styles.texto}>
        <span className={styles.nome}>{servico.nome}</span>
        {servico.descricao && <span className={styles.descricao}>{servico.descricao}</span>}
        <span className={styles.duracao}>{duracao(servico.duracaoMinutos)}</span>
      </span>
      <span className={styles.preco}>{moeda(servico.preco)}</span>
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
