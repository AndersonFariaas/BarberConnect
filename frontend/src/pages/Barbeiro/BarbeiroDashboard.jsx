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
import { data as formatarData, dataPorExtenso, hora, primeiroNome } from '../../utils/formatadores';
import { perfilBarbeiroAtivo } from './perfilBarbeiro';

/** Painel do barbeiro (RF32): atendimentos do dia, próximos, concluídos e bloqueios. */
export function BarbeiroDashboard() {
  const { usuario } = useAuth();
  const perfil = perfilBarbeiroAtivo(usuario);
  const { dados, carregando, erro, recarregar } = useApi(() => dashboardService.barbeiro(), ['dashboard-barbeiro'], { ativo: Boolean(perfil) });

  if (!perfil) {
    return <EmptyState nivel={1} titulo="Perfil de barbeiro inativo" descricao="Fale com o proprietário da barbearia para reativar seu perfil." />;
  }
  return (
    <div className="pilha">
      <div className="cabecalho-pagina">
        <div>
          <h1>Olá, {primeiroNome(usuario.nome)}!</h1>
          <p>{perfil.barbeariaNome}{dados ? ` · ${dataPorExtenso(dados.data)}` : ''}</p>
        </div>
        <Button variante="secundario" para="/barbeiro/agenda">Abrir agenda</Button>
      </div>
      {carregando && !dados && <Loading />}
      {erro && <ErrorMessage erro={erro} aoTentarNovamente={recarregar} />}
      {dados && (
        <>
          <div className="grade">
            <StatCard titulo="Atendimentos hoje" valor={dados.atendimentosDoDia.length} destaque />
            <StatCard titulo="Próximos atendimentos" valor={dados.proximosAtendimentos.length} descricao="A partir de agora" />
            <StatCard titulo="Concluídos no mês" valor={dados.concluidosNoMes} />
            <StatCard titulo="Bloqueios futuros" valor={dados.bloqueiosFuturos.length} />
          </div>
          <Card titulo="Atendimentos de hoje">
            {dados.atendimentosDoDia.length ? (
              <div className="pilha">
                {dados.atendimentosDoDia.map((a) => <AgendamentoItem key={a.id} agendamento={a} perspectiva="profissional" aoAlterar={recarregar} />)}
              </div>
            ) : (
              <p className="texto-secundario">Nenhum atendimento marcado para hoje.</p>
            )}
          </Card>
          <div className="campos-2">
            <Card titulo="Próximos horários">
              {dados.proximosAtendimentos.length ? (
                <ul className="pilha" style={{ listStyle: 'none', padding: 0 }}>
                  {dados.proximosAtendimentos.slice(0, 6).map((a) => (
                    <li key={a.id}><strong>{formatarData(a.data)} {hora(a.horarioInicio)}</strong> · {a.servico.nome} · {a.cliente.nome}</li>
                  ))}
                </ul>
              ) : <p className="texto-secundario">Nenhum atendimento futuro.</p>}
            </Card>
            <Card titulo="Bloqueios e folgas" acoes={<Button variante="fantasma" tamanho="sm" para="/barbeiro/disponibilidade">Gerenciar</Button>}>
              {dados.bloqueiosFuturos.length ? (
                <ul className="pilha" style={{ listStyle: 'none', padding: 0 }}>
                  {dados.bloqueiosFuturos.slice(0, 6).map((b) => (
                    <li key={b.id}>
                      <strong>{formatarData(b.data)}</strong> · {b.tipo === 'FOLGA' ? 'Folga' : `${hora(b.horaInicio)}–${hora(b.horaFim)}`}{b.motivo ? ` · ${b.motivo}` : ''}
                    </li>
                  ))}
                </ul>
              ) : <p className="texto-secundario">Nenhum bloqueio cadastrado.</p>}
            </Card>
          </div>
        </>
      )}
    </div>
  );
}
