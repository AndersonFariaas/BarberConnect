import { useState } from 'react';
import { EmptyState } from '../../components/EmptyState/EmptyState';
import { ErrorMessage } from '../../components/ErrorMessage/ErrorMessage';
import { Select } from '../../components/FormField/FormField';
import { GerenciarBloqueios } from '../../components/GerenciarBloqueios/GerenciarBloqueios';
import { Loading } from '../../components/Loading/Loading';
import { useApi } from '../../hooks/useApi';
import { barbeiroService } from '../../services/barbeiroService';
import { AreaProprietario } from './AreaProprietario';

/** Bloqueios e folgas da equipe, cadastrados pelo proprietário (RF19). */
export function ProprietarioBloqueios() {
  return (
    <AreaProprietario titulo="Bloqueios e folgas" descricao="Feche horários ou dias na agenda de um barbeiro.">
      {(atual) => <Conteudo key={atual.id} barbeariaId={atual.id} />}
    </AreaProprietario>
  );
}

function Conteudo({ barbeariaId }) {
  const barbeiros = useApi(() => barbeiroService.listar(barbeariaId), ['barbeiros', barbeariaId]);
  const [escolhido, setEscolhido] = useState(null);

  if (barbeiros.carregando && !barbeiros.dados) return <Loading />;
  if (barbeiros.erro) return <ErrorMessage erro={barbeiros.erro} aoTentarNovamente={barbeiros.recarregar} />;
  const ativos = barbeiros.dados ?? [];
  if (ativos.length === 0) return <EmptyState titulo="Nenhum barbeiro ativo" descricao="Cadastre a equipe antes de criar bloqueios." />;
  const barbeiroId = escolhido ?? ativos[0].id;

  return (
    <>
      <div style={{ maxWidth: 360 }}>
        <Select rotulo="Barbeiro" value={barbeiroId} onChange={(e) => setEscolhido(Number(e.target.value))}
          opcoes={ativos.map((b) => ({ valor: b.id, rotulo: b.nome }))} />
      </div>
      <GerenciarBloqueios key={barbeiroId} barbeiroId={barbeiroId} />
    </>
  );
}
