import { Link } from 'react-router-dom';
import { Logo } from '../Logo/Logo';
import styles from './Footer.module.css';

export function Footer() {
  return (
    <footer className={styles.rodape}>
      <div className={`container ${styles.interno}`}>
        <div className={styles.sobre}>
          <Logo claro />
          <p>Agendamento online para as barbearias do seu bairro. Sem pagamento antecipado: você paga direto no atendimento.</p>
        </div>
        <nav aria-label="Rodapé" className={styles.links}>
          <Link to="/barbearias">Encontrar barbearia</Link>
          <Link to="/cadastro?perfil=proprietario">Cadastrar minha barbearia</Link>
          <Link to="/termos">Termos de Uso</Link>
          <Link to="/privacidade">Política de Privacidade</Link>
        </nav>
      </div>
      <p className={styles.copyright}>© {new Date().getFullYear()} BarberConnect · Projeto acadêmico</p>
    </footer>
  );
}
