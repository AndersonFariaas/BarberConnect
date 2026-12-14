import { useContext } from 'react';
import { ToastContexto } from '../contexts/contextos';

export function useToast() {
  const contexto = useContext(ToastContexto);
  if (!contexto) throw new Error('useToast precisa estar dentro de <ToastProvider>');
  return contexto;
}
