import { Link, Navigate, useNavigate, useSearchParams } from 'react-router-dom';
import { Alert } from '../../components/Alert/Alert';
import { Button } from '../../components/Button/Button';
import { Checkbox, Input } from '../../components/FormField/FormField';
import { useAuth } from '../../hooks/useAuth';
import { useForm } from '../../hooks/useForm';
import { useToast } from '../../hooks/useToast';
import { email, obrigatorio, senhaForte, tamanhoMaximo, telefone, validar } from '../../utils/validadores';
import { destinoDepoisDoLogin } from '../Login/destino';
import styles from './Auth.module.css';

const regras = (v) => {
  const erros = validar(v, {
    nome: [obrigatorio, (n) => tamanhoMaximo(n, 120)],
    email: [obrigatorio, email, (e) => tamanhoMaximo(e, 160)],
    telefone: [obrigatorio, telefone],
    senha: [obrigatorio, senhaForte],
    confirmacao: [obrigatorio],
  });
  if (!erros.confirmacao && v.confirmacao !== v.senha) erros.confirmacao = 'As senhas não conferem.';
  if (!v.maiorDeIdade) erros.maiorDeIdade = 'É preciso ter 18 anos ou mais.';
  if (!v.aceiteTermos) erros.aceiteTermos = 'É preciso aceitar os Termos de Uso e a Política de Privacidade.';
  return erros;
};

/** Cadastro público: cliente ou proprietário (RF01, RF02). */
export function Register() {
  const { usuario, registrar } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const form = useForm({
    perfil: params.get('perfil') === 'proprietario' ? 'PROPRIETARIO' : 'CLIENTE',
    nome: '', email: '', telefone: '', senha: '', confirmacao: '', maiorDeIdade: false, aceiteTermos: false,
  }, regras);
  const { valores: v, erros, handleChange } = form;

  const cadastrar = form.handleSubmit(async ({ confirmacao: _c, ...dados }) => {
    const novo = await registrar({ ...dados, nome: dados.nome.trim(), email: dados.email.trim() });
    toast.sucesso('Conta criada! Bem-vindo(a) ao BarberConnect.');
    navigate(destinoDepoisDoLogin(novo, params.get('redirect')), { replace: true });
  });

  if (usuario) return <Navigate to={destinoDepoisDoLogin(usuario, params.get('redirect'))} replace />;

  return (
    <>
      <h1 className={styles.titulo}>Criar conta</h1>
      <p className={styles.subtitulo}>Grátis para clientes e para barbearias.</p>
      <form noValidate onSubmit={cadastrar} className="pilha">
        {form.erroGeral && <Alert tipo="erro">{form.erroGeral}</Alert>}
        <fieldset className={styles.perfis}>
          <legend>Tipo de conta</legend>
          <label className={styles.perfil}>
            <input type="radio" name="perfil" value="CLIENTE" checked={v.perfil === 'CLIENTE'} onChange={handleChange} />
            <strong>Sou cliente</strong>
            <span>Quero marcar horários</span>
          </label>
          <label className={styles.perfil}>
            <input type="radio" name="perfil" value="PROPRIETARIO" checked={v.perfil === 'PROPRIETARIO'} onChange={handleChange} />
            <strong>Tenho barbearia</strong>
            <span>Quero receber agendamentos</span>
          </label>
        </fieldset>
        <Input rotulo="Nome completo" name="nome" autoComplete="name" value={v.nome} onChange={handleChange} erro={erros.nome} obrigatorio maxLength={120} />
        <Input rotulo="E-mail" name="email" type="email" autoComplete="email" value={v.email} onChange={handleChange} erro={erros.email} obrigatorio />
        <Input rotulo="Celular" name="telefone" type="tel" inputMode="tel" autoComplete="tel" value={v.telefone} onChange={handleChange} erro={erros.telefone} obrigatorio placeholder="(11) 98765-4321" />
        <Input rotulo="Senha" name="senha" type="password" autoComplete="new-password" value={v.senha} onChange={handleChange} erro={erros.senha} obrigatorio dica="Mínimo de 8 caracteres, com letras e números." />
        <Input rotulo="Confirme a senha" name="confirmacao" type="password" autoComplete="new-password" value={v.confirmacao} onChange={handleChange} erro={erros.confirmacao} obrigatorio />
        <Checkbox rotulo="Declaro ter 18 anos ou mais." name="maiorDeIdade" checked={v.maiorDeIdade} onChange={handleChange} erro={erros.maiorDeIdade} />
        <Checkbox
          name="aceiteTermos" checked={v.aceiteTermos} onChange={handleChange} erro={erros.aceiteTermos}
          rotulo={<>Li e aceito os <Link to="/termos" target="_blank">Termos de Uso</Link> e a <Link to="/privacidade" target="_blank">Política de Privacidade</Link>.</>}
        />
        <Button type="submit" bloco carregando={form.enviando}>Criar conta</Button>
      </form>
      <p className={styles.rodape}>Já tem conta? <Link to={params.get('redirect') ? `/login?redirect=${encodeURIComponent(params.get('redirect'))}` : '/login'}>Entrar</Link></p>
    </>
  );
}
