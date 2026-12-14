import { EmptyState } from '../../components/EmptyState/EmptyState';
import { GerenciarBloqueios } from '../../components/GerenciarBloqueios/GerenciarBloqueios';
import { useAuth } from '../../hooks/useAuth';
import { perfilBarbeiroAtivo } from './perfilBarbeiro';

export function DisponibilidadeBarbeiro() {
  const { usuario } = useAuth();
  const perfil = perfilBarbeiroAtivo(usuario);
  if (!perfil) return <EmptyState nivel={1} titulo="Perfil de barbeiro inativo" />;
  return (
    <div className="pilha">
      <div className="cabecalho-pagina">
        <div>
          <h1>Bloqueios e folgas</h1>
          <p>Feche horários específicos ou dias inteiros na sua agenda.</p>
        </div>
      </div>
      <GerenciarBloqueios barbeiroId={perfil.barbeiroId} />
    </div>
  );
}
