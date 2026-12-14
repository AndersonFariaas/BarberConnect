import { http } from './api';

export const authService = {
  login: (email, senha) => http.post('/auth/login', { email, senha }),
  cadastrar: (dados) => http.post('/auth/register', dados),
  me: () => http.get('/auth/me'),
  /**
   * Devolve { token, expiraEm, usuario }: os tokens anteriores deixam de valer. aceiteTermos só vai no corpo
   * quando a conta ainda não tem o aceite registrado (criada por terceiros).
   */
  alterarSenha: (senhaAtual, novaSenha, aceiteTermos) =>
    http.patch('/auth/senha', aceiteTermos === undefined ? { senhaAtual, novaSenha } : { senhaAtual, novaSenha, aceiteTermos }),
};
