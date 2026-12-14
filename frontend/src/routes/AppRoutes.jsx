import { lazy, Suspense } from 'react';
import { Outlet, Route, Routes, useLocation } from 'react-router-dom';
import { ErrorBoundary } from '../components/ErrorBoundary/ErrorBoundary';
import { Loading } from '../components/Loading/Loading';
import { ProtectedRoute } from '../components/ProtectedRoute/ProtectedRoute';
import { RoleRoute } from '../components/RoleRoute/RoleRoute';
import { ProprietarioProvider } from '../contexts/ProprietarioProvider';
import { AuthLayout } from '../layouts/AuthLayout';
import { DashboardLayout } from '../layouts/DashboardLayout';
import { PublicLayout } from '../layouts/PublicLayout';
import { AlterarSenha } from '../pages/AlterarSenha/AlterarSenha';
import { BarbeariaDetails } from '../pages/BarbeariaDetails/BarbeariaDetails';
import { Barbearias } from '../pages/Barbearias/Barbearias';
import { Home } from '../pages/Home/Home';
import { AcessoNegado, NotFound, Privacidade, Termos } from '../pages/Institucional/Institucional';
import { Login } from '../pages/Login/Login';
import { Register } from '../pages/Register/Register';
import { MudancaDeRota } from './MudancaDeRota';

// Áreas logadas em pacotes separados: o visitante da vitrine não baixa o código do painel.
const carregar = (importar, nome) => lazy(() => importar().then((m) => ({ default: m[nome] })));
const Agendamento = carregar(() => import('../pages/Agendamento/Agendamento'), 'Agendamento');
const Perfil = carregar(() => import('../pages/Perfil/Perfil'), 'Perfil');
const ClienteDashboard = carregar(() => import('../pages/Cliente/ClienteDashboard'), 'ClienteDashboard');
const MeusAgendamentos = carregar(() => import('../pages/Cliente/MeusAgendamentos'), 'MeusAgendamentos');
const BarbeiroDashboard = carregar(() => import('../pages/Barbeiro/BarbeiroDashboard'), 'BarbeiroDashboard');
const AgendaBarbeiro = carregar(() => import('../pages/Barbeiro/AgendaBarbeiro'), 'AgendaBarbeiro');
const DisponibilidadeBarbeiro = carregar(() => import('../pages/Barbeiro/DisponibilidadeBarbeiro'), 'DisponibilidadeBarbeiro');
const ProprietarioDashboard = carregar(() => import('../pages/Proprietario/ProprietarioDashboard'), 'ProprietarioDashboard');
const ProprietarioAgenda = carregar(() => import('../pages/Proprietario/ProprietarioAgenda'), 'ProprietarioAgenda');
const ProprietarioBarbearias = carregar(() => import('../pages/Proprietario/ProprietarioBarbearias'), 'ProprietarioBarbearias');
const ProprietarioBarbeiros = carregar(() => import('../pages/Proprietario/ProprietarioBarbeiros'), 'ProprietarioBarbeiros');
const ProprietarioServicos = carregar(() => import('../pages/Proprietario/ProprietarioServicos'), 'ProprietarioServicos');
const ProprietarioHorarios = carregar(() => import('../pages/Proprietario/ProprietarioHorarios'), 'ProprietarioHorarios');
const ProprietarioBloqueios = carregar(() => import('../pages/Proprietario/ProprietarioBloqueios'), 'ProprietarioBloqueios');
const AdminDashboard = carregar(() => import('../pages/Admin/AdminDashboard'), 'AdminDashboard');
const AdminUsuarios = carregar(() => import('../pages/Admin/AdminUsuarios'), 'AdminUsuarios');
const AdminBarbearias = carregar(() => import('../pages/Admin/AdminBarbearias'), 'AdminBarbearias');

export function AppRoutes() {
  const { pathname } = useLocation();
  return (
    <ErrorBoundary local={pathname}>
      <MudancaDeRota />
      <Suspense fallback={<Loading />}>
        <Routes>
          <Route element={<PublicLayout />}>
            <Route index element={<Home />} />
            <Route path="barbearias" element={<Barbearias />} />
            <Route path="barbearias/:id" element={<BarbeariaDetails />} />
            <Route path="barbearias/:id/agendar" element={<Agendamento />} />
            <Route path="termos" element={<Termos />} />
            <Route path="privacidade" element={<Privacidade />} />
            <Route path="acesso-negado" element={<AcessoNegado />} />
            <Route path="*" element={<NotFound />} />
          </Route>

          <Route element={<AuthLayout />}>
            <Route path="login" element={<Login />} />
            <Route path="cadastro" element={<Register />} />
            <Route path="alterar-senha" element={<ProtectedRoute><AlterarSenha /></ProtectedRoute>} />
          </Route>

          <Route element={<ProtectedRoute><DashboardLayout /></ProtectedRoute>}>
            <Route path="perfil" element={<Perfil />} />
            <Route path="cliente" element={<RoleRoute perfis={['CLIENTE']} />}>
              <Route index element={<ClienteDashboard />} />
              <Route path="agendamentos" element={<MeusAgendamentos />} />
            </Route>
            <Route path="barbeiro" element={<RoleRoute perfis={['BARBEIRO']} />}>
              <Route index element={<BarbeiroDashboard />} />
              <Route path="agenda" element={<AgendaBarbeiro />} />
              <Route path="disponibilidade" element={<DisponibilidadeBarbeiro />} />
            </Route>
            <Route path="proprietario" element={<RoleRoute perfis={['PROPRIETARIO']}><ProprietarioProvider><Outlet /></ProprietarioProvider></RoleRoute>}>
              <Route index element={<ProprietarioDashboard />} />
              <Route path="agenda" element={<ProprietarioAgenda />} />
              <Route path="barbearias" element={<ProprietarioBarbearias />} />
              <Route path="barbeiros" element={<ProprietarioBarbeiros />} />
              <Route path="servicos" element={<ProprietarioServicos />} />
              <Route path="horarios" element={<ProprietarioHorarios />} />
              <Route path="bloqueios" element={<ProprietarioBloqueios />} />
            </Route>
            <Route path="admin" element={<RoleRoute perfis={['ADMIN']} />}>
              <Route index element={<AdminDashboard />} />
              <Route path="usuarios" element={<AdminUsuarios />} />
              <Route path="barbearias" element={<AdminBarbearias />} />
            </Route>
          </Route>
        </Routes>
      </Suspense>
    </ErrorBoundary>
  );
}
