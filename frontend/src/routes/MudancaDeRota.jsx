import { useEffect, useRef } from 'react';
import { useLocation } from 'react-router-dom';
import { tituloDaRota } from './titulos';

/**
 * A cada navegação: atualiza o título da aba, volta ao topo e leva o foco ao conteúdo
 * principal (leitores de tela anunciam a nova página). Não age no primeiro carregamento.
 */
export function MudancaDeRota() {
  const { pathname } = useLocation();
  const primeira = useRef(true);

  useEffect(() => {
    document.title = tituloDaRota(pathname);
    if (primeira.current) {
      primeira.current = false;
      return;
    }
    window.scrollTo(0, 0);
    document.getElementById('conteudo')?.focus({ preventScroll: true });
  }, [pathname]);

  return null;
}
