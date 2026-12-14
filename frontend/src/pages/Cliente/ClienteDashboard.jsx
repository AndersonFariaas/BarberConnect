import { AgendamentoItem } from '../../components/AgendamentoItem/AgendamentoItem';
import { Button } from '../../components/Button/Button';
import { Card } from '../../components/Card/Card';
import { EmptyState } from '../../components/EmptyState/EmptyState';
import { ErrorMessage } from '../../components/ErrorMessage/ErrorMessage';
import { Loading } from '../../components/Loading/Loading';
import { StatCard } from '../../components/StatCard/StatCard';
import { useApi } from '../../hooks/useApi';
import { useAuth } from '../../hooks/useAuth';
import { dashboardService } from '../../services/dashboardService';
import { primeiroNome } from '../../utils/formatadores';

/** Painel do cliente (RF31). */
export function ClienteDashboard() {
  const { usuario } = useAuth();
  const { dados, carregando, erro, recarregar } = useApi(() => dashboardService.cliente(), ['dashboard-cliente']);

  return (
    <div className="pilha">
      <div className="cabecalho-pagina">
        <div>
          <h1>Olá, {primeiroNome(usuario.nome)}!</h1>
          <p>Seus horários e atalhos em um só lugar.</p>
        </div>
        <Button para="/barbearias">Agendar horário</Button>
      </div>
      {carregando && !dados && <Loading />}
      {erro && <ErrorMessage erro={erro} aoTentarNovamente={recarregar} />}
      {dados && (
        <>
          <div className="grade">
            <StatCard titulo="Agendamentos futuros" valor={dados.agendamentosFuturos} descricao={`Limite de ${dados.limiteAgendamentosFuturos} ao mesmo tempo`} destaque />
            <StatCard titulo="Atendimentos recentes" valor={dados.ultimosAtendimentos.length} descricao="Últimos registrados" />
          </div>
          <Card titulo="Próximo atendimento" acoes={<Button variante="fantasma" tamanho="sm" para="/cliente/agendamentos">Ver todos</Button>}>
            {dados.proximoAgendamento ? (
              <AgendamentoItem agendamento={dados.proximoAgendamento} aoAlterar={recarregar} />
            ) : (
              <EmptyState titulo="Nenhum horário marcado" descricao="Encontre uma barbearia e escolha um horário livre." acao={<Button para="/barbearias">Encontrar barbearia</Button>} />
            )}
          </Card>
          <Card titulo="Últimos atendimentos">
            {dados.ultimosAtendimentos.length ? (
              <div className="pilha">
                {dados.ultimosAtendimentos.map((a) => <AgendamentoItem key={a.id} agendamento={a} />)}
              </div>
            ) : (
              <p className="texto-secundario">Seu histórico aparecerá aqui depois do primeiro atendimento.</p>
            )}
          </Card>
        </>
      )}
    </div>
  );
}
