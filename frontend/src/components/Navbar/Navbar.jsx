import { useEffect, useId, useState } from 'react';
import { NavLink, useLocation } from 'react-router-dom';
import { useAuth } from '../../hooks/useAuth';
import { PERFIS, ROTA_INICIAL } from '../../utils/constantes';
import { primeiroNome } from '../../utils/formatadores';
import { Button } from '../Button/Button';
import { Logo } from '../Logo/Logo';
import styles from './Navbar.module.css';

export function Navbar() {
  const { usuario, logout } = useAuth();
  const [aberto, setAberto] = useState(false);
  const menuId = useId();
  const { pathname } = useLocation();

  // fecha o menu do celular ao trocar de página
  const [paginaAnterior, setPaginaAnterior] = useState(pathname);
  if (paginaAnterior !== pathname) {
    setPaginaAnterior(pathname);
    setAberto(false);
  }

  useEffect(() => {
    if (!aberto) return undefined;
    const fechar = (e) => e.key === 'Escape' && setAberto(false);
    document.addEventListener('keydown', fechar);
    return () => document.removeEventListener('keydown', fechar);
  }, [aberto]);

  return (
    <header className={styles.navbar}>
      <div className={`container ${styles.interno}`}>
        <Logo claro />
        <button
          type="button"
          className={styles.hamburguer}
          aria-expanded={aberto}
          aria-controls={menuId}
          onClick={() => setAberto((v) => !v)}
        >
          <span aria-hidden="true">{aberto ? '×' : '☰'}</span>
          <span className="sr-only">{aberto ? 'Fechar menu' : 'Abrir menu'}</span>
        </button>
        <nav id={menuId} className={`${styles.menu} ${aberto ? styles.aberto : ''}`} aria-label="Principal">
          <NavLink to="/barbearias" className={styles.link}>Barbearias</NavLink>
          <a href="/#como-funciona" className={styles.link}>Como funciona</a>
          {usuario ? (
            <>
              <NavLink to={ROTA_INICIAL[usuario.role]} className={styles.link}>Minha área</NavLink>
              <NavLink to="/perfil" className={styles.link}>
                {primeiroNome(usuario.nome)} <span className={styles.perfil}>({PERFIS[usuario.role]})</span>
              </NavLink>
              <Button variante="claro" tamanho="sm" onClick={logout}>Sair</Button>
            </>
          ) : (
            <>
              <NavLink to="/login" className={styles.link}>Entrar</NavLink>
              <Button para="/cadastro" tamanho="sm">Criar conta</Button>
            </>
          )}
        </nav>
      </div>
    </header>
  );
}
