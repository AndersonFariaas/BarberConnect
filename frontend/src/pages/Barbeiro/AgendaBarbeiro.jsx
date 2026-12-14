import { useState } from 'react';
import { AgendamentoItem } from '../../components/AgendamentoItem/AgendamentoItem';
import { Button } from '../../components/Button/Button';
import { Card } from '../../components/Card/Card';
import { EmptyState } from '../../components/EmptyState/EmptyState';
import { ErrorMessage } from '../../components/ErrorMessage/ErrorMessage';
import { Input } from '../../components/FormField/FormField';
import { LinhaDoTempo } from '../../components/LinhaDoTempo/LinhaDoTempo';
import { Loading } from '../../components/Loading/Loading';
import { useApi } from '../../hooks/useApi';
import { useAuth } from '../../hooks/useAuth';
import { agendamentoService } from '../../services/agendamentoService';
import { disponibilidadeService } from '../../services/disponibilidadeService';
import { dataPorExtenso, hoje, somarDias } from '../../utils/formatadores';
import styles from '../Cliente/Abas.module.css';
import { perfilBarbeiroAtivo } from './perfilBarbeiro';

/** Agenda do dia e da semana do barbeiro (RF18). */
export function AgendaBarbeiro() {
  const { usuario } = useAuth();
  const perfil = perfilBarbeiroAtivo(usuario);
  const [data, setData] = useState(hoje());
  const [visao, setVisao] = useState('dia');
  const fim = visao === 'dia' ? data : somarDias(data, 6);

  const linha = useApi(() => disponibilidadeService.agendaDoDia(perfil.barbeiroId, data), ['agenda-dia', perfil?.barbeiroId, data], { ativo: Boolean(perfil) && visao === 'dia' });
  const lista = useApi(
    () => agendamentoService.listar({ barbeiroId: perfil.barbeiroId, dataInicio: data, dataFim: fim, size: 50 }),
    ['agenda-lista', perfil?.barbeiroId, data, fim],
    { ativo: Boolean(perfil) },
  );

  if (!perfil) return <EmptyState nivel={1} titulo="Perfil de barbeiro inativo" />;

  function recarregar() {
    linha.recarregar();
    lista.recarregar();
  }

  const porDia = new Map();
  for (const a of lista.dados?.conteudo ?? []) {
    if (!porDia.has(a.data)) porDia.set(a.data, []);
    porDia.get(a.data).push(a);
  }

  return (
    <div className="pilha">
      <div className="cabecalho-pagina">
        <div>
          <h1>Minha agenda</h1>
          <p>{perfil.barbeariaNome}</p>
        </div>
      </div>
      <div className="linha">
        <Button variante="secundario" tamanho="sm" onClick={() => setData(somarDias(data, visao === 'dia' ? -1 : -7))} aria-label="Período anterior">←</Button>
        <Input rotulo="Data" type="date" value={data} onChange={(e) => e.target.value && setData(e.target.value)} />
        <Button variante="secundario" tamanho="sm" onClick={() => setData(somarDias(data, visao === 'dia' ? 1 : 7))} aria-label="Próximo período">→</Button>
        <Button variante="fantasma" tamanho="sm" onClick={() => setData(hoje())}>Hoje</Button>
        <div role="tablist" aria-label="Visualização" className={styles.abas}>
          {[['dia', 'Dia'], ['semana', 'Semana']].map(([valor, rotulo]) => (
            <button key={valor} type="button" role="tab" aria-selected={visao === valor} className={styles.aba} onClick={() => setVisao(valor)}>{rotulo}</button>
          ))}
        </div>
      </div>

      {visao === 'dia' && (
        <Card titulo={`Linha do tempo · ${dataPorExtenso(data)}`}>
          {linha.carregando && !linha.dados && <Loading compacto />}
          {linha.erro && <ErrorMessage erro={linha.erro} aoTentarNovamente={linha.recarregar} />}
          {linha.dados && <LinhaDoTempo agenda={linha.dados} />}
        </Card>
      )}

      <Card titulo={visao === 'dia' ? 'Atendimentos do dia' : `Semana de ${dataPorExtenso(data, { weekday: undefined })}`}>
        {lista.carregando && !lista.dados && <Loading compacto />}
        {lista.erro && <ErrorMessage erro={lista.erro} aoTentarNovamente={lista.recarregar} />}
        {lista.dados && lista.dados.conteudo.length === 0 && <p className="texto-secundario">Nenhum atendimento neste período.</p>}
        {[...porDia.entries()].map(([dia, itens]) => (
          <section key={dia} className="pilha" aria-label={dataPorExtenso(dia)}>
            {visao === 'semana' && <h3 className={styles.diaSemana}>{dataPorExtenso(dia)}</h3>}
            {itens.map((a) => <AgendamentoItem key={a.id} agendamento={a} perspectiva="profissional" aoAlterar={recarregar} />)}
          </section>
        ))}
      </Card>
    </div>
  );
}
