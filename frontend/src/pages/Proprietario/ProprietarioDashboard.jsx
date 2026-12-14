import { Button } from '../../components/Button/Button';
import { Card } from '../../components/Card/Card';
import { ErrorMessage } from '../../components/ErrorMessage/ErrorMessage';
import { Loading } from '../../components/Loading/Loading';
import { StatCard } from '../../components/StatCard/StatCard';
import { useApi } from '../../hooks/useApi';
import { barbeariaService } from '../../services/barbeariaService';
import { dashboardService } from '../../services/dashboardService';
import { AreaProprietario } from './AreaProprietario';
import styles from './Proprietario.module.css';

/** Painel do proprietário (RF33) com a lista do que falta para abrir a agenda online. */
export function ProprietarioDashboard() {
  return (
    <AreaProprietario titulo="Painel da barbearia" descricao="Movimento de hoje e do mês.">
      {(atual) => <Conteudo barbeariaId={atual.id} />}
    </AreaProprietario>
  );
}

function Conteudo({ barbeariaId }) {
  const painel = useApi(() => dashboardService.proprietario(barbeariaId), ['dashboard-prop', barbeariaId]);
  const detalhe = useApi(() => barbeariaService.detalhar(barbeariaId), ['barbearia', barbeariaId]);

  if ((painel.carregando && !painel.dados) || (detalhe.carregando && !detalhe.dados)) return <Loading />;
  if (painel.erro) return <ErrorMessage erro={painel.erro} aoTentarNovamente={painel.recarregar} />;
  if (detalhe.erro) return <ErrorMessage erro={detalhe.erro} aoTentarNovamente={detalhe.recarregar} />;
  const d = painel.dados;
  const b = detalhe.dados;
  if (!d || !b) return null;

  const itens = [
    ['Barbearia ativa', b.status === 'ATIVA', '/proprietario/barbearias'],
    ['Horário de funcionamento cadastrado', b.horarios.some((h) => h.ativo), '/proprietario/horarios'],
    ['Ao menos um serviço ativo', d.servicosAtivos > 0, '/proprietario/servicos'],
    ['Ao menos um barbeiro ativo com serviços', b.barbeiros.some((p) => p.ativo && p.servicos.some((s) => s.ativo)), '/proprietario/barbeiros'],
  ];

  return (
    <>
      {!b.agendavel && (
        <Card titulo="Falta pouco para receber agendamentos">
          <p className="texto-secundario" style={{ marginBottom: 'var(--esp-3)' }}>
            {b.motivoIndisponibilidade ?? 'Complete os itens abaixo para abrir a agenda online.'}
          </p>
          <ul className={styles.checklist}>
            {itens.map(([rotulo, ok, para]) => (
              <li key={rotulo}>
                <span className={ok ? styles.ok : styles.pendente} aria-hidden="true">{ok ? '✓' : '•'}</span>
                <span>{rotulo} — {ok ? 'feito' : <Button variante="fantasma" tamanho="sm" para={para}>resolver</Button>}</span>
              </li>
            ))}
          </ul>
        </Card>
      )}
      <div className="grade">
        <StatCard titulo="Agendamentos hoje" valor={d.agendamentosHoje} destaque />
        <StatCard titulo="Agendamentos futuros" valor={d.agendamentosFuturos} />
        <StatCard titulo="Concluídos no mês" valor={d.concluidosNoMes} />
        <StatCard titulo="Cancelados no mês" valor={d.canceladosNoMes} />
        <StatCard titulo="Faltas no mês" valor={d.faltasNoMes} />
        <StatCard titulo="Equipe e serviços" valor={`${d.barbeirosAtivos} · ${d.servicosAtivos}`} descricao="Barbeiros ativos · serviços ativos" />
      </div>
      <div className="linha">
        <Button para="/proprietario/agenda">Ver agenda</Button>
        {b.status === 'ATIVA' && <Button variante="secundario" para={`/barbearias/${b.id}`}>Ver página pública</Button>}
      </div>
    </>
  );
}
