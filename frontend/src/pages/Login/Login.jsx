import { Link, Navigate, useNavigate, useSearchParams } from 'react-router-dom';
import { Alert } from '../../components/Alert/Alert';
import { Button } from '../../components/Button/Button';
import { Input } from '../../components/FormField/FormField';
import { useAuth } from '../../hooks/useAuth';
import { useForm } from '../../hooks/useForm';
import { email, obrigatorio, validar } from '../../utils/validadores';
import { destinoDepoisDoLogin } from './destino';
import styles from '../Register/Auth.module.css';

const regras = (v) => validar(v, { email: [obrigatorio, email], senha: [obrigatorio] });

export function Login() {
  const { usuario, login } = useAuth();
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const redirect = params.get('redirect');
  const form = useForm({ email: '', senha: '' }, regras);
  const { valores: v, erros, handleChange } = form;

  const entrar = form.handleSubmit(async ({ email: e, senha }) => {
    const logado = await login(e.trim(), senha);
    navigate(destinoDepoisDoLogin(logado, redirect), { replace: true });
  });

  // Já logado (ou login concluído enquanto a próxima página carrega): mesmo destino do envio.
  if (usuario) return <Navigate to={destinoDepoisDoLogin(usuario, redirect)} replace />;

  const cadastro = redirect ? `/cadastro?redirect=${encodeURIComponent(redirect)}` : '/cadastro';
  return (
    <>
      <h1 className={styles.titulo}>Entrar</h1>
      <p className={styles.subtitulo}>Acesse seus agendamentos e a agenda da sua barbearia.</p>
      <form noValidate onSubmit={entrar} className="pilha">
        {params.get('expirada') && !form.erroGeral && <Alert tipo="aviso">Sua sessão expirou. Entre novamente para continuar.</Alert>}
        {form.erroGeral && <Alert tipo="erro">{form.erroGeral}</Alert>}
        <Input rotulo="E-mail" name="email" type="email" autoComplete="email" value={v.email} onChange={handleChange} erro={erros.email} obrigatorio />
        <Input rotulo="Senha" name="senha" type="password" autoComplete="current-password" value={v.senha} onChange={handleChange} erro={erros.senha} obrigatorio />
        <Button type="submit" bloco carregando={form.enviando}>Entrar</Button>
      </form>
      <p className={styles.rodape}>Ainda não tem conta? <Link to={cadastro}>Cadastre-se</Link></p>
    </>
  );
}
