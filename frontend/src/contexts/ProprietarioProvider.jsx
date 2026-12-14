import { useCallback, useMemo, useState } from 'react';
import { useApi } from '../hooks/useApi';
import { barbeariaService } from '../services/barbeariaService';
import { ProprietarioContexto } from './contextos';

const CHAVE = 'bc.barbeariaAtual';

export function ProprietarioProvider({ children }) {
  const { dados, carregando, erro, recarregar } = useApi(() => barbeariaService.minhas(), ['minhas']);
  const [escolhida, setEscolhida] = useState(() => Number(localStorage.getItem(CHAVE)) || null);

  const barbearias = useMemo(() => dados ?? [], [dados]);
  const atual = barbearias.find((b) => b.id === escolhida) ?? barbearias[0] ?? null;

  const selecionar = useCallback((id) => {
    localStorage.setItem(CHAVE, String(id));
    setEscolhida(Number(id));
  }, []);

  const valor = useMemo(
    () => ({ barbearias, atual, selecionar, carregando: carregando && !dados, erro, recarregar }),
    [barbearias, atual, selecionar, carregando, dados, erro, recarregar],
  );
  return <ProprietarioContexto.Provider value={valor}>{children}</ProprietarioContexto.Provider>;
}
