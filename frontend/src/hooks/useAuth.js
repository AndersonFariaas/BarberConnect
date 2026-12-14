import { useContext } from 'react';
import { AuthContexto } from '../contexts/contextos';

export function useAuth() {
  const contexto = useContext(AuthContexto);
  if (!contexto) throw new Error('useAuth precisa estar dentro de <AuthProvider>');
  return contexto;
}
