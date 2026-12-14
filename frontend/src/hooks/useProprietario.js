import { useContext } from 'react';
import { ProprietarioContexto } from '../contexts/contextos';

/** Barbearias do proprietário e a barbearia selecionada no painel. */
export function useProprietario() {
  const contexto = useContext(ProprietarioContexto);
  if (!contexto) throw new Error('useProprietario precisa estar dentro de <ProprietarioProvider>');
  return contexto;
}
