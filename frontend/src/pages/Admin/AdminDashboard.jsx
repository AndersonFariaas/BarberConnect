import { Button } from '../../components/Button/Button';
import { Card } from '../../components/Card/Card';
import { ErrorMessage } from '../../components/ErrorMessage/ErrorMessage';
import { Loading } from '../../components/Loading/Loading';
import { StatCard } from '../../components/StatCard/StatCard';
import { Table } from '../../components/Table/Table';
import { useApi } from '../../hooks/useApi';
import { adminService } from '../../services/dashboardService';
import { PERFIS, STATUS_AGENDAMENTO, STATUS_BARBEARIA } from '../../utils/constantes';

const soma = (mapa) => Object.values(mapa ?? {}).reduce((t, n) => t + n, 0);

/** Painel administrativo (RF34): usuários, barbearias e agendamentos. */
export function AdminDashboard() {
  const { dados: d, carregando, erro, recarregar } = useApi(() => adminService.estatisticas(), ['estatisticas']);

  return (
    <div className="pilha">
      <div className="cabecalho-pagina">
        <div>
          <h1>Administração</h1>
          <p>Visão geral da plataforma.</p>
        </div>
        <div className="linha">
          <Button variante="secundario" para="/admin/usuarios">Usuários</Button>
          <Button variante="secundario" para="/admin/barbearias">Barbearias</Button>
        </div>
      </div>
      {carregando && !d && <Loading />}
      {erro && <ErrorMessage erro={erro} aoTentarNovamente={recarregar} />}
      {d && (
        <>
          <div className="grade">
            <StatCard titulo="Usuários ativos" valor={d.usuarios.reduce((t, u) => t + u.ativos, 0)} destaque />
            <StatCard titulo="Barbearias ativas" valor={d.barbearias.ATIVA ?? 0} descricao={`${soma(d.barbearias)} no total`} />
            <StatCard titulo="Agendamentos no mês" valor={soma(d.agendamentosNoMes)} />
            <StatCard titulo="Agendamentos (total)" valor={soma(d.agendamentosTotal)} />
          </div>
          <div className="campos-2">
            <Card titulo="Usuários por perfil">
              <Table
                legenda="Usuários por perfil"
                chave={(l) => l.role}
                linhas={d.usuarios}
                colunas={[
                  { chave: 'role', titulo: 'Perfil', render: (u) => PERFIS[u.role] },
                  { chave: 'ativos', titulo: 'Ativos', alinhar: 'direita' },
                  { chave: 'inativos', titulo: 'Inativos', alinhar: 'direita' },
                ]}
              />
            </Card>
            <Card titulo="Barbearias por situação">
              <Table
                legenda="Barbearias por situação"
                chave={(l) => l.status}
                linhas={Object.keys(STATUS_BARBEARIA).map((status) => ({ status, total: d.barbearias[status] ?? 0 }))}
                colunas={[
                  { chave: 'status', titulo: 'Situação', render: (l) => STATUS_BARBEARIA[l.status] },
                  { chave: 'total', titulo: 'Quantidade', alinhar: 'direita' },
                ]}
              />
            </Card>
          </div>
          <Card titulo="Agendamentos por status">
            <Table
              legenda="Agendamentos por status, no mês e no total"
              chave={(l) => l.status}
              linhas={Object.keys(STATUS_AGENDAMENTO).map((status) => ({
                status, mes: d.agendamentosNoMes[status] ?? 0, total: d.agendamentosTotal[status] ?? 0,
              }))}
              colunas={[
                { chave: 'status', titulo: 'Status', render: (l) => STATUS_AGENDAMENTO[l.status] },
                { chave: 'mes', titulo: 'No mês', alinhar: 'direita' },
                { chave: 'total', titulo: 'Total', alinhar: 'direita' },
              ]}
            />
          </Card>
        </>
      )}
    </div>
  );
}
