import { startTransition, useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { authService } from '../services/authService';
import { ouvirEventosDaApi } from '../services/api';
import { limparRascunhos, limparSessao, salvarSessao, tokenAtual } from '../services/sessao';
import { AuthContexto } from './contextos';

/**
 * Sessão do usuário. As permissões exibidas aqui só melhoram a navegação:
 * quem autoriza de fato é o backend, a cada requisição.
 */
export function AuthProvider({ children }) {
  const navigate = useNavigate();
  const location = useLocation();
  const localAtual = useRef(location);
  const [verificarAoIniciar] = useState(() => Boolean(tokenAtual()));
  const [estado, setEstado] = useState({ usuario: null, verificando: verificarAoIniciar });

  useEffect(() => {
    localAtual.current = location;
  }, [location]);

  useEffect(() => {
    if (!verificarAoIniciar) return undefined;
    let ativo = true;
    authService.me().then(
      (usuario) => ativo && setEstado({ usuario, verificando: false }),
      (erro) => {
        if (erro.status === 401) limparSessao();
        if (ativo) setEstado({ usuario: null, verificando: false });
      },
    );
    return () => {
      ativo = false;
    };
  }, [verificarAoIniciar]);

  useEffect(
    () =>
      ouvirEventosDaApi((evento) => {
        if (evento === 'sessao-expirada') {
          limparSessao();
          const { pathname, search } = localAtual.current;
          const destino = encodeURIComponent(pathname + search);
          // mesma transição: a rota protegida não chega a ver "sem usuário" antes da navegação
          startTransition(() => {
            setEstado({ usuario: null, verificando: false });
            navigate(`/login?expirada=1&redirect=${destino}`, { replace: true });
          });
        } else if (evento === 'senha-provisoria') {
          navigate('/alterar-senha', { replace: true });
        }
      }),
    [navigate],
  );

  const iniciarSessao = useCallback(async (resposta) => {
    salvarSessao(resposta);
    const usuario = await authService.me();
    setEstado({ usuario, verificando: false });
    return usuario;
  }, []);

  const login = useCallback(
    async (email, senha) => iniciarSessao(await authService.login(email, senha)),
    [iniciarSessao],
  );

  const registrar = useCallback(
    async (dados) => iniciarSessao(await authService.cadastrar(dados)),
    [iniciarSessao],
  );

  const logout = useCallback(() => {
    limparSessao();
    limparRascunhos();
    startTransition(() => {
      setEstado({ usuario: null, verificando: false });
      navigate('/', { replace: true });
    });
  }, [navigate]);

  /** A API derruba os tokens anteriores à troca e devolve um novo para esta sessão (ADR-23). */
  const trocarSenha = useCallback(
    async (senhaAtual, novaSenha, aceiteTermos) =>
      iniciarSessao(await authService.alterarSenha(senhaAtual, novaSenha, aceiteTermos)),
    [iniciarSessao],
  );

  const recarregarUsuario = useCallback(async () => {
    const usuario = await authService.me();
    setEstado({ usuario, verificando: false });
    return usuario;
  }, []);

  const valor = useMemo(
    () => ({ ...estado, login, registrar, logout, trocarSenha, recarregarUsuario }),
    [estado, login, registrar, logout, trocarSenha, recarregarUsuario],
  );

  return <AuthContexto.Provider value={valor}>{children}</AuthContexto.Provider>;
}
