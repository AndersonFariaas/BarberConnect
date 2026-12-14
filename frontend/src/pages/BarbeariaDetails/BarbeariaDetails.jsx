import { useEffect } from 'react';
import { useParams } from 'react-router-dom';
import { Alert } from '../../components/Alert/Alert';
import { BarbeiroCard } from '../../components/BarbeiroCard/BarbeiroCard';
import { Button } from '../../components/Button/Button';
import { EmptyState } from '../../components/EmptyState/EmptyState';
import { ErrorMessage } from '../../components/ErrorMessage/ErrorMessage';
import { Loading } from '../../components/Loading/Loading';
import { ServicoCard } from '../../components/ServicoCard/ServicoCard';
import { StatusBadge } from '../../components/StatusBadge/StatusBadge';
import { useApi } from '../../hooks/useApi';
import { useAuth } from '../../hooks/useAuth';
import { barbeariaService } from '../../services/barbeariaService';
import { DIAS_SEMANA } from '../../utils/constantes';
import { cep, hora, telefone } from '../../utils/formatadores';
import { urlImagem } from '../../utils/imagem';
import styles from './BarbeariaDetails.module.css';

/** Página da barbearia (RF10): dados, serviços, profissionais e horários. */
export function BarbeariaDetails() {
  const { id } = useParams();
  const { usuario } = useAuth();
  const { dados: b, carregando, erro, recarregar } = useApi(() => barbeariaService.detalhar(id), ['barbearia', id]);
  const nome = b?.nome;
  useEffect(() => {
    if (nome) document.title = `${nome} · BarberConnect`;
  }, [nome]);

  if (carregando && !b) return <Loading />;
  if (erro) {
    return (
      <div className="pagina container">
        {erro.status === 404 ? (
          <EmptyState nivel={1} titulo="Barbearia não encontrada" descricao="Ela pode ter sido removida ou o endereço está incorreto." acao={<Button para="/barbearias">Ver barbearias</Button>} />
        ) : (
          <ErrorMessage erro={erro} aoTentarNovamente={recarregar} />
        )}
      </div>
    );
  }
  if (!b) return null;

  const horarios = Object.keys(DIAS_SEMANA).map((dia) => ({
    dia: Number(dia), horario: b.horarios.find((h) => h.diaSemana === Number(dia) && h.ativo),
  }));
  const podeAgendar = b.agendavel && (!usuario || usuario.role === 'CLIENTE');
  const servicos = b.servicos.filter((s) => s.ativo);
  const barbeiros = b.barbeiros.filter((p) => p.ativo);
  const e = b.endereco;

  return (
    <>
      <section className={styles.topo}>
        <div className={`container ${styles.topoInterno}`}>
          <img src={urlImagem(b.imagem)} alt={`Fachada ou ambiente da ${b.nome}`} className={styles.imagem} />
          <div className={styles.resumo}>
            {b.status !== 'ATIVA' && <StatusBadge status={b.status} tipo="barbearia" />}
            <h1 className={styles.nome}>{b.nome}</h1>
            <p className={styles.local}>{e.bairro} · {e.cidade}/{e.estado}</p>
            {b.descricao && <p className={styles.descricao}>{b.descricao}</p>}
            {podeAgendar && <Button para={`/barbearias/${b.id}/agendar`}>Agendar horário</Button>}
            {b.agendavel && usuario && usuario.role !== 'CLIENTE' && (
              <p className={styles.aviso}>Agendamentos online são feitos com uma conta de cliente.</p>
            )}
          </div>
        </div>
      </section>

      <div className="pagina container">
        {!b.agendavel && (
          <div style={{ marginBottom: 'var(--esp-6)' }}>
            <Alert tipo="aviso" titulo="Agendamento online indisponível">
              {b.motivoIndisponibilidade ?? 'Esta barbearia ainda não está recebendo agendamentos online.'}
            </Alert>
          </div>
        )}
        <div className={styles.colunas}>
          <div className="pilha">
            <section aria-labelledby="titulo-servicos" className="pilha">
              <h2 id="titulo-servicos">Serviços e preços</h2>
              {servicos.length ? servicos.map((s) => <ServicoCard key={s.id} servico={s} />) : <p className="texto-secundario">Nenhum serviço cadastrado.</p>}
            </section>
            <section aria-labelledby="titulo-equipe" className="pilha">
              <h2 id="titulo-equipe">Profissionais</h2>
              {barbeiros.length ? barbeiros.map((p) => <BarbeiroCard key={p.id} barbeiro={p} />) : <p className="texto-secundario">Nenhum profissional cadastrado.</p>}
            </section>
          </div>
          <aside className="pilha">
            <section className="painel" aria-labelledby="titulo-horarios">
              <h2 id="titulo-horarios" className={styles.subtitulo}>Horário de funcionamento</h2>
              <dl className={styles.horarios}>
                {horarios.map(({ dia, horario }) => (
                  <div key={dia} className={styles.linhaHorario}>
                    <dt>{DIAS_SEMANA[dia]}</dt>
                    <dd>
                      {horario ? `${hora(horario.horaAbertura)}–${hora(horario.horaFechamento)}` : 'Fechado'}
                      {horario?.intervaloInicio && (
                        <span className={styles.pausa}>pausa {hora(horario.intervaloInicio)}–{hora(horario.intervaloFim)}</span>
                      )}
                    </dd>
                  </div>
                ))}
              </dl>
            </section>
            <section className="painel" aria-labelledby="titulo-contato">
              <h2 id="titulo-contato" className={styles.subtitulo}>Endereço e contato</h2>
              <address className={styles.endereco}>
                {e.endereco}, {e.numero}{e.complemento ? ` — ${e.complemento}` : ''}<br />
                {e.bairro} · {e.cidade}/{e.estado} · CEP {cep(e.cep)}<br />
                <a href={`tel:${(b.telefone || '').replace(/\D/g, '')}`}>{telefone(b.telefone)}</a>
                {b.email && <><br /><a href={`mailto:${b.email}`}>{b.email}</a></>}
              </address>
            </section>
          </aside>
        </div>
      </div>
    </>
  );
}
