import { Button } from '../../components/Button/Button';
import { EmptyState } from '../../components/EmptyState/EmptyState';
import { ErrorMessage } from '../../components/ErrorMessage/ErrorMessage';
import { Select } from '../../components/FormField/FormField';
import { Loading } from '../../components/Loading/Loading';
import { StatusBadge } from '../../components/StatusBadge/StatusBadge';
import { useProprietario } from '../../hooks/useProprietario';
import styles from './Proprietario.module.css';

/**
 * Cabeçalho comum às telas do proprietário: título, seletor da barbearia (quem tem mais de
 * uma) e os estados de carregamento/erro/sem barbearia. `children` recebe a barbearia atual.
 */
export function AreaProprietario({ titulo, descricao, acoes, children }) {
  const { barbearias, atual, selecionar, carregando, erro, recarregar } = useProprietario();

  if (carregando) return <Loading />;
  if (erro) return <ErrorMessage erro={erro} aoTentarNovamente={recarregar} />;
  if (!atual) {
    return (
      <EmptyState nivel={1}
        titulo="Cadastre sua barbearia"
        descricao="Comece pelos dados da barbearia. Depois cadastre serviços, horários e a equipe."
        acao={<Button para="/proprietario/barbearias?nova=1">Cadastrar barbearia</Button>}
      />
    );
  }
  return (
    <div className="pilha">
      <div className="cabecalho-pagina">
        <div>
          <h1>{titulo}</h1>
          {descricao && <p>{descricao}</p>}
        </div>
        <div className={styles.cabecalhoAcoes}>
          {barbearias.length > 1 ? (
            <Select
              rotulo="Barbearia"
              value={atual.id}
              onChange={(e) => selecionar(e.target.value)}
              opcoes={barbearias.map((b) => ({ valor: b.id, rotulo: b.nome }))}
            />
          ) : (
            <p className={styles.nomeBarbearia}>{atual.nome}</p>
          )}
          {atual.status !== 'ATIVA' && <StatusBadge status={atual.status} tipo="barbearia" />}
          {acoes}
        </div>
      </div>
      {children(atual)}
    </div>
  );
}
