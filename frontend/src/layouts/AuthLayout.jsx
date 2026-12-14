import { Outlet } from 'react-router-dom';
import { Logo } from '../components/Logo/Logo';
import styles from './Layouts.module.css';

export function AuthLayout() {
  return (
    <main id="conteudo" className={styles.auth}>
      <div className={styles.authCaixa}>
        <div className={styles.authLogo}><Logo /></div>
        <Outlet />
      </div>
    </main>
  );
}
