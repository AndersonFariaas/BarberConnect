// Guarda o token de acesso no navegador (arquitetura.md §9.3). O token nunca vai para a URL.
const CHAVE_TOKEN = 'bc.token';
const CHAVE_EXPIRA = 'bc.expiraEm';

export function salvarSessao({ token, expiraEm }) {
  localStorage.setItem(CHAVE_TOKEN, token);
  localStorage.setItem(CHAVE_EXPIRA, expiraEm);
}

export function limparSessao() {
  localStorage.removeItem(CHAVE_TOKEN);
  localStorage.removeItem(CHAVE_EXPIRA);
}

/** Prefixo dos rascunhos do agendamento guardados na sessionStorage (um por barbearia). */
export const PREFIXO_RASCUNHO_AGENDAMENTO = 'bc.agendamento.';

/** No logout, o rascunho (com a observação digitada) não fica para a próxima pessoa no mesmo navegador. */
export function limparRascunhos() {
  for (const chave of Object.keys(sessionStorage)) {
    if (chave.startsWith(PREFIXO_RASCUNHO_AGENDAMENTO)) sessionStorage.removeItem(chave);
  }
}

/** Token válido ou null (descarta o token vencido sem chamar a API). */
export function tokenAtual(agora = Date.now()) {
  const token = localStorage.getItem(CHAVE_TOKEN);
  const expiraEm = Date.parse(localStorage.getItem(CHAVE_EXPIRA) || '');
  if (!token || Number.isNaN(expiraEm) || expiraEm <= agora) {
    if (token) limparSessao();
    return null;
  }
  return token;
}
