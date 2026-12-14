import { Alert } from '../Alert/Alert';
import { Button } from '../Button/Button';

/** Erro ao carregar dados, com opção de tentar de novo. */
export function ErrorMessage({ erro, aoTentarNovamente, titulo = 'Não foi possível carregar.' }) {
  return (
    <Alert
      tipo="erro"
      titulo={titulo}
      acao={aoTentarNovamente && <Button variante="secundario" tamanho="sm" onClick={aoTentarNovamente}>Tentar novamente</Button>}
    >
      {erro?.mensagem ?? 'Ocorreu um erro inesperado.'}
    </Alert>
  );
}
