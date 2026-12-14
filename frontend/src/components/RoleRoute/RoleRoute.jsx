import { Navigate, Outlet } from 'react-router-dom';
import { useAuth } from '../../hooks/useAuth';

/** Restringe a página a alguns perfis. Usar dentro de <ProtectedRoute>. */
export function RoleRoute({ perfis, children }) {
  const { usuario } = useAuth();
  if (!usuario || !perfis.includes(usuario.role)) return <Navigate to="/acesso-negado" replace />;
  return children ?? <Outlet />;
}
