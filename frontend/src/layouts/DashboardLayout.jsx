import { Outlet } from 'react-router-dom';
import { Navbar } from '../components/Navbar/Navbar';
import { Sidebar } from '../components/Sidebar/Sidebar';
import { useAuth } from '../hooks/useAuth';
import styles from './Layouts.module.css';

export function DashboardLayout() {
  const { usuario } = useAuth();
  return (
    <>
      <a href="#conteudo" className="pular-conteudo">Pular para o conteúdo</a>
      <Navbar />
      <div className={styles.painel}>
        <Sidebar role={usuario?.role} />
        <main id="conteudo" tabIndex={-1} className={styles.painelConteudo}>
          <Outlet />
        </main>
      </div>
    </>
  );
}
