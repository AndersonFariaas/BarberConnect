import { Link } from 'react-router-dom';
import { urlImagem } from '../../utils/imagem';
import styles from './BarbeariaCard.module.css';

/** Cartão da vitrine (resumo da barbearia). */
export function BarbeariaCard({ barbearia }) {
  const { id, nome, endereco, imagem, servicos = [], agendavel } = barbearia;
  return (
    <article className={styles.card}>
      <img src={urlImagem(imagem)} alt="" className={styles.imagem} loading="lazy" />
      <div className={styles.conteudo}>
        <h3 className={styles.nome}>
          <Link to={`/barbearias/${id}`} className={styles.link}>{nome}</Link>
        </h3>
        <p className={styles.local}>{endereco?.bairro} · {endereco?.cidade}/{endereco?.estado}</p>
        {servicos.length > 0 && (
          <ul className={styles.servicos} aria-label="Serviços">
            {servicos.slice(0, 3).map((s) => <li key={s}>{s}</li>)}
            {servicos.length > 3 && <li>+{servicos.length - 3}</li>}
          </ul>
        )}
        <p className={agendavel ? styles.disponivel : styles.indisponivel}>
          {agendavel ? 'Agendamento online disponível' : 'Agendamento indisponível no momento'}
        </p>
      </div>
    </article>
  );
}
