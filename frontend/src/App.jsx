import { AuthProvider } from './contexts/AuthProvider';
import { ToastProvider } from './contexts/ToastProvider';
import { AppRoutes } from './routes/AppRoutes';

/** Precisa estar dentro de um Router (BrowserRouter em main.jsx, MemoryRouter nos testes). */
export function App() {
  return (
    <ToastProvider>
      <AuthProvider>
        <AppRoutes />
      </AuthProvider>
    </ToastProvider>
  );
}
