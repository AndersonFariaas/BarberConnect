import { API_ORIGEM } from '../config';
import barbeariaPadrao from '../assets/barbearia-padrao.svg';

/** A API devolve o caminho relativo da imagem (/uploads/...), servido pelo backend. */
export function urlImagem(caminho) {
  if (!caminho) return barbeariaPadrao;
  return caminho.startsWith('/') ? `${API_ORIGEM}${caminho}` : barbeariaPadrao;
}
