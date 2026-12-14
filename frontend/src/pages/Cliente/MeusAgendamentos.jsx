import { useSearchParams } from 'react-router-dom';
import { AgendamentoItem } from '../../components/AgendamentoItem/AgendamentoItem';
import { Button } from '../../components/Button/Button';
import { EmptyState } from '../../components/EmptyState/EmptyState';
import { ErrorMessage } from '../../components/ErrorMessage/ErrorMessage';
import { Loading } from '../../components/Loading/Loading';
import { Pagination } from '../../components/Pagination/Pagination';
import { useApi } from '../../hooks/useApi';
import { agendamentoService } from '../../services/agendamentoService';
import styles from './Abas.module.css';

const ABAS = [
  ['FUTUROS', 'Próximos'],
  ['HISTORICO', 'Histórico'],
];

/** Agendamentos do cliente: próximos e histórico, com status (RF14–RF16). */
export function MeusAgendamentos() {
  const [params, setParams] = useSearchParams();
  const periodo = params.get('periodo') === 'HISTORICO' ? 'HISTORICO' : 'FUTUROS';
  const pagina = Math.max(Number(params.get('pagina') ?? 1) - 1, 0);
  const { dados, carregando, erro, recarregar } = useApi(
    () => agendamentoService.listar({ periodo, page: pagina, size: 10 }),
    ['meus', periodo, pagina],
  );

  return (
    <div className="pilha">
      <div className="cabecalho-pagina">
        <div>
          <h1>Meus agendamentos</h1>
          <p>Remarque ou cancele com até 2 horas de antecedência.</p>
        </div>
        <Button para="/barbearias">Novo agendamento</Button>
      </div>
      <div role="tablist" aria-label="Período" className={styles.abas}>
        {ABAS.map(([valor, rotulo]) => (
          <button
            key={valor}
            type="button"
            role="tab"
            aria-selected={periodo === valor}
            className={styles.aba}
            onClick={() => setParams(valor === 'FUTUROS' ? {} : { periodo: valor })}
          >
            {rotulo}
          </button>
        ))}
      </div>
      <div role="tabpanel" aria-label={periodo === 'FUTUROS' ? 'Próximos' : 'Histórico'} className="pilha">
        {carregando && !dados && <Loading />}
        {erro && <ErrorMessage erro={erro} aoTentarNovamente={recarregar} />}
        {dados && dados.conteudo.length === 0 && (
          periodo === 'FUTUROS' ? (
            <EmptyState titulo="Nenhum horário marcado" descricao="Que tal agendar o próximo corte?" acao={<Button para="/barbearias">Encontrar barbearia</Button>} />
          ) : (
            <EmptyState titulo="Sem histórico ainda" descricao="Atendimentos concluídos, cancelados e faltas aparecem aqui." />
          )
        )}
        {dados?.conteudo.map((a) => <AgendamentoItem key={a.id} agendamento={a} aoAlterar={recarregar} />)}
        {dados && (
          <Pagination
            pagina={dados.pagina}
            totalPaginas={dados.totalPaginas}
            aoMudar={(p) => setParams({ ...(periodo === 'HISTORICO' ? { periodo } : {}), ...(p ? { pagina: String(p + 1) } : {}) })}
          />
        )}
      </div>
    </div>
  );
}
