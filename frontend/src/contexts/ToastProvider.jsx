import { useCallback, useMemo, useRef, useState } from 'react';
import { Toast } from '../components/Toast/Toast';
import { ToastContexto } from './contextos';

const DURACAO_MS = 6000;

export function ToastProvider({ children }) {
  const [toasts, setToasts] = useState([]);
  const proximoId = useRef(0);

  const remover = useCallback((id) => setToasts((lista) => lista.filter((t) => t.id !== id)), []);

  const notificar = useCallback(
    (tipo, mensagem) => {
      proximoId.current += 1;
      const id = proximoId.current;
      setToasts((lista) => [...lista.slice(-3), { id, tipo, mensagem }]);
      setTimeout(() => remover(id), DURACAO_MS);
    },
    [remover],
  );

  const valor = useMemo(
    () => ({
      sucesso: (mensagem) => notificar('sucesso', mensagem),
      erro: (mensagem) => notificar('erro', mensagem),
      aviso: (mensagem) => notificar('aviso', mensagem),
    }),
    [notificar],
  );

  return (
    <ToastContexto.Provider value={valor}>
      {children}
      <Toast toasts={toasts} aoFechar={remover} />
    </ToastContexto.Provider>
  );
}
