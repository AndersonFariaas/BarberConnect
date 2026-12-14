import { useNavigate } from 'react-router-dom';
import { BarbeariaCard } from '../../components/BarbeariaCard/BarbeariaCard';
import { Button } from '../../components/Button/Button';
import { EmptyState } from '../../components/EmptyState/EmptyState';
import { ErrorMessage } from '../../components/ErrorMessage/ErrorMessage';
import { Loading } from '../../components/Loading/Loading';
import { SearchBar } from '../../components/SearchBar/SearchBar';
import { useApi } from '../../hooks/useApi';
import { barbeariaService } from '../../services/barbeariaService';
import styles from './Home.module.css';

const PASSOS = [
  ['Encontre', 'Pesquise barbearias pelo nome, cidade, bairro ou serviço e compare preços e profissionais.'],
  ['Escolha', 'Selecione o barbeiro, o serviço e um horário livre de verdade, atualizado na hora.'],
  ['Compareça', 'Receba a confirmação na sua área de cliente. Precisa mudar? Remarque ou cancele com até 2 h de antecedência.'],
];

export function Home() {
  const navigate = useNavigate();
  const destaques = useApi(() => barbeariaService.destaques(), ['destaques']);
  const filtros = useApi(() => barbeariaService.filtros(), ['filtros']);

  function buscar({ nome, cidade }) {
    const params = new URLSearchParams();
    if (nome) params.set('nome', nome);
    if (cidade) params.set('cidade', cidade);
    const consulta = params.toString();
    navigate(`/barbearias${consulta ? `?${consulta}` : ''}`);
  }

  return (
    <>
      <section className={styles.hero}>
        <div className={`container ${styles.heroInterno}`}>
          <p className={styles.selo}>Barbearias do seu bairro, agenda online</p>
          <h1 className={styles.titulo}>Seu horário marcado em poucos toques, <span>sem fila e sem ligação.</span></h1>
          <p className={styles.subtitulo}>Veja os horários livres de cada barbeiro, escolha o serviço e pague direto na barbearia.</p>
          <SearchBar cidades={filtros.dados?.cidades ?? []} aoBuscar={buscar} />
        </div>
      </section>

      <section className={`container ${styles.secao}`} aria-labelledby="titulo-destaques">
        <div className="cabecalho-pagina">
          <div>
            <h2 id="titulo-destaques">Barbearias em destaque</h2>
            <p>Estabelecimentos com agenda aberta para você marcar agora.</p>
          </div>
          <Button variante="secundario" para="/barbearias">Ver todas</Button>
        </div>
        {destaques.carregando && <Loading />}
        {destaques.erro && <ErrorMessage erro={destaques.erro} aoTentarNovamente={destaques.recarregar} />}
        {destaques.dados?.length === 0 && (
          <EmptyState titulo="Ainda não há barbearias com agenda aberta" descricao="Volte em breve ou cadastre a sua." />
        )}
        {destaques.dados?.length > 0 && (
          <div className="grade">
            {destaques.dados.map((b) => <BarbeariaCard key={b.id} barbearia={b} />)}
          </div>
        )}
      </section>

      <section id="como-funciona" className={styles.como} aria-labelledby="titulo-como">
        <div className="container">
          <h2 id="titulo-como">Como funciona</h2>
          <ol className={styles.passos}>
            {PASSOS.map(([titulo, texto], i) => (
              <li key={titulo} className={styles.passo}>
                <span className={styles.numero} aria-hidden="true">{i + 1}</span>
                <h3>{titulo}</h3>
                <p>{texto}</p>
              </li>
            ))}
          </ol>
        </div>
      </section>

      <section className={`container ${styles.secao}`} aria-labelledby="titulo-beneficios">
        <h2 id="titulo-beneficios" className="sr-only">Benefícios</h2>
        <div className={styles.beneficios}>
          <article className={styles.beneficio}>
            <h3>Para clientes</h3>
            <ul>
              <li>Horários livres em tempo real, sem reserva duplicada.</li>
              <li>Preço e duração de cada serviço antes de marcar.</li>
              <li>Histórico dos atendimentos e lembrete do próximo horário.</li>
            </ul>
            <Button para="/cadastro">Criar conta de cliente</Button>
          </article>
          <article className={`${styles.beneficio} ${styles.escuro}`}>
            <h3>Para barbearias</h3>
            <ul>
              <li>Agenda da equipe organizada, com bloqueios e folgas.</li>
              <li>Clientes novos encontrando você pela vitrine do bairro.</li>
              <li>Painel com atendimentos do dia, cancelamentos e faltas.</li>
            </ul>
            <Button para="/cadastro?perfil=proprietario">Cadastrar minha barbearia</Button>
          </article>
        </div>
      </section>
    </>
  );
}
