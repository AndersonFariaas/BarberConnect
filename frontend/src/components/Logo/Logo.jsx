import { Link } from 'react-router-dom';
import logo from '../../assets/logo.svg';
import styles from './Logo.module.css';

export function Logo({ claro = false }) {
  return (
    <Link to="/" className={`${styles.logo} ${claro ? styles.claro : ''}`} aria-label="BarberConnect, página inicial">
      <img src={logo} alt="" width="32" height="32" />
      <span>Barber<strong>Connect</strong></span>
    </Link>
  );
}
