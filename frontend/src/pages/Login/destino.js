import { ROTA_INICIAL } from '../../utils/constantes';
import { caminhoInterno } from '../../utils/validadores';

/**
 * Para onde ir depois do login/cadastro. O parâmetro "redirect" só é aceito se for um
 * caminho interno (evita redirecionamento aberto para outro site).
 */
export function destinoDepoisDoLogin(usuario, redirect) {
  if (usuario.deveAlterarSenha) return '/alterar-senha';
  if (redirect && caminhoInterno(redirect)) return redirect;
  return ROTA_INICIAL[usuario.role] ?? '/';
}
