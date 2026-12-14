/** Perfil de barbeiro ativo do usuário logado (um barbeiro atende em uma barbearia). */
export function perfilBarbeiroAtivo(usuario) {
  return usuario?.perfisBarbeiro?.find((p) => p.ativo) ?? null;
}
