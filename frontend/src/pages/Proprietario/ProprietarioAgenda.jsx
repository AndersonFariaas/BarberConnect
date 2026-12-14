import { useState } from 'react';
import { AgendamentoItem } from '../../components/AgendamentoItem/AgendamentoItem';
import { EmptyState } from '../../components/EmptyState/EmptyState';
import { ErrorMessage } from '../../components/ErrorMessage/ErrorMessage';
import { Input, Select } from '../../components/FormField/FormField';
import { Loading } from '../../components/Loading/Loading';
import { Pagination } from '../../components/Pagination/Pagination';
import { useApi } from '../../hooks/useApi';
import { agendamentoService } from '../../services/agendamentoService';
import { barbeiroService } from '../../services/barbeiroService';
import { STATUS_AGENDAMENTO } from '../../utils/constantes';
import { hoje, somarDias } from '../../utils/formatadores';
import { AreaProprietario } from './AreaProprietario';

/** Agenda da barbearia com filtros por período, barbeiro e status (RF17). */
export function ProprietarioAgenda() {
  return (
    <AreaProprietario titulo="Agenda" descricao="Todos os atendimentos da barbearia.">
      {(atual) => <Conteudo key={atual.id} barbeariaId={atual.id} />}
    </AreaProprietario>
  );
}

function Conteudo({ barbeariaId }) {
  const [filtros, setFiltros] = useState({ dataInicio: hoje(), dataFim: somarDias(hoje(), 7), barbeiroId: '', status: '' });
  const [pagina, setPagina] = useState(0);
  const barbeiros = useApi(() => barbeiroService.listar(barbeariaId, true), ['barbeiros', barbeariaId, 'todos']);
  const lista = useApi(
    () => agendamentoService.listar({ barbeariaId, ...filtros, page: pagina, size: 20 }),
    ['agenda-barbearia', barbeariaId, filtros, pagina],
  );
  const mudar = (campo) => (e) => {
    setFiltros((f) => ({ ...f, [campo]: e.target.value }));
    setPagina(0);
  };

  return (
    <>
      <form className="filtros" aria-label="Filtros da agenda" onSubmit={(e) => e.preventDefault()}>
        <Input rotulo="De" type="date" value={filtros.dataInicio} onChange={mudar('dataInicio')} />
        <Input rotulo="Até" type="date" value={filtros.dataFim} min={filtros.dataInicio} onChange={mudar('dataFim')} />
        <Select rotulo="Barbeiro" value={filtros.barbeiroId} vazio="Todos" onChange={mudar('barbeiroId')}
          opcoes={(barbeiros.dados ?? []).map((b) => ({ valor: b.id, rotulo: b.nome }))} />
        <Select rotulo="Status" value={filtros.status} vazio="Todos" onChange={mudar('status')}
          opcoes={Object.entries(STATUS_AGENDAMENTO).map(([valor, rotulo]) => ({ valor, rotulo }))} />
      </form>
      {lista.carregando && !lista.dados && <Loading />}
      {lista.erro && <ErrorMessage erro={lista.erro} aoTentarNovamente={lista.recarregar} />}
      {lista.dados && lista.dados.conteudo.length === 0 && <EmptyState titulo="Nenhum atendimento no período" descricao="Ajuste os filtros para ver outras datas." />}
      <div className="pilha" aria-busy={lista.carregando}>
        {lista.dados?.conteudo.map((a) => <AgendamentoItem key={a.id} agendamento={a} perspectiva="profissional" aoAlterar={lista.recarregar} />)}
      </div>
      {lista.dados && <Pagination pagina={lista.dados.pagina} totalPaginas={lista.dados.totalPaginas} aoMudar={setPagina} />}
    </>
  );
}
