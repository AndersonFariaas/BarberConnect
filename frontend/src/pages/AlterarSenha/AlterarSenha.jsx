import { Link, useNavigate } from 'react-router-dom';
import { Alert } from '../../components/Alert/Alert';
import { Button } from '../../components/Button/Button';
import { Checkbox, Input } from '../../components/FormField/FormField';
import { useAuth } from '../../hooks/useAuth';
import { useForm } from '../../hooks/useForm';
import { useToast } from '../../hooks/useToast';
import { ROTA_INICIAL } from '../../utils/constantes';
import { obrigatorio, senhaForte, validar } from '../../utils/validadores';
import styles from '../Register/Auth.module.css';

const regras = (precisaAceitarTermos) => (v) => {
  const erros = validar(v, { senhaAtual: [obrigatorio], novaSenha: [obrigatorio, senhaForte], confirmacao: [obrigatorio] });
  if (!erros.novaSenha && v.novaSenha === v.senhaAtual) erros.novaSenha = 'A nova senha precisa ser diferente da atual.';
  if (!erros.confirmacao && v.confirmacao !== v.novaSenha) erros.confirmacao = 'As senhas não conferem.';
  if (precisaAceitarTermos && !v.aceiteTermos) erros.aceiteTermos = 'É preciso aceitar os Termos de Uso e a Política de Privacidade.';
  return erros;
};

/**
 * Troca de senha (RF06). Obrigatória no primeiro acesso com senha provisória. Contas criadas pelo proprietário ou
 * pelo administrador ainda não aceitaram os Termos e a Política de Privacidade: o aceite é pedido (e gravado) aqui.
 */
export function AlterarSenha() {
  const { usuario, trocarSenha, logout } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const precisaAceitarTermos = usuario?.termosAceitos === false;
  const form = useForm({ senhaAtual: '', novaSenha: '', confirmacao: '', aceiteTermos: false }, regras(precisaAceitarTermos));
  const { valores: v, erros, handleChange } = form;

  const salvar = form.handleSubmit(async ({ senhaAtual, novaSenha, aceiteTermos }) => {
    const atualizado = await trocarSenha(senhaAtual, novaSenha, precisaAceitarTermos ? aceiteTermos : undefined);
    toast.sucesso('Senha alterada com sucesso.');
    navigate(ROTA_INICIAL[atualizado.role], { replace: true });
  });

  return (
    <>
      <h1 className={styles.titulo}>Alterar senha</h1>
      <p className={styles.subtitulo}>{usuario?.email}</p>
      <form noValidate onSubmit={salvar} className="pilha">
        {usuario?.deveAlterarSenha && (
          <Alert tipo="aviso" titulo="Defina uma senha pessoal">
            Você entrou com uma senha provisória. Crie uma nova senha para continuar.
          </Alert>
        )}
        {form.erroGeral && <Alert tipo="erro">{form.erroGeral}</Alert>}
        <Input rotulo={usuario?.deveAlterarSenha ? 'Senha provisória' : 'Senha atual'} name="senhaAtual" type="password" autoComplete="current-password" value={v.senhaAtual} onChange={handleChange} erro={erros.senhaAtual} obrigatorio />
        <Input rotulo="Nova senha" name="novaSenha" type="password" autoComplete="new-password" value={v.novaSenha} onChange={handleChange} erro={erros.novaSenha} obrigatorio dica="Mínimo de 8 caracteres, com letras e números." />
        <Input rotulo="Confirme a nova senha" name="confirmacao" type="password" autoComplete="new-password" value={v.confirmacao} onChange={handleChange} erro={erros.confirmacao} obrigatorio />
        {precisaAceitarTermos && (
          <Checkbox
            name="aceiteTermos" checked={v.aceiteTermos} onChange={handleChange} erro={erros.aceiteTermos}
            rotulo={<>Li e aceito os <Link to="/termos" target="_blank">Termos de Uso</Link> e a <Link to="/privacidade" target="_blank">Política de Privacidade</Link>.</>}
          />
        )}
        <Button type="submit" bloco carregando={form.enviando}>Salvar nova senha</Button>
        {usuario?.deveAlterarSenha ? (
          <Button variante="fantasma" bloco onClick={logout}>Sair</Button>
        ) : (
          <Button variante="fantasma" bloco onClick={() => navigate(-1)}>Voltar</Button>
        )}
      </form>
    </>
  );
}
