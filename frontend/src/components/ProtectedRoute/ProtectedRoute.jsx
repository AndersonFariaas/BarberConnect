import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { useAuth } from '../../hooks/useAuth';
import { Loading } from '../Loading/Loading';

/**
 * Exige login. Melhora a navegação, mas não protege dados: a API valida o token sempre.
 * Com senha provisória, a única página liberada é a de troca de senha.
 */
export function ProtectedRoute({ children }) {
  const { usuario, verificando } = useAuth();
  const location = useLocation();

  if (verificando) return <Loading texto="Verificando sua sessão…" />;
  if (!usuario) {
    const destino = encodeURIComponent(location.pathname + location.search);
    return <Navigate to={`/login?redirect=${destino}`} replace />;
  }
  if (usuario.deveAlterarSenha && location.pathname !== '/alterar-senha') {
    return <Navigate to="/alterar-senha" replace />;
  }
  return children ?? <Outlet />;
}
