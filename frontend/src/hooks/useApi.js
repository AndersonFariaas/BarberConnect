import { useCallback, useEffect, useRef, useState } from 'react';

/**
 * Carrega dados da API e acompanha carregamento e erro.
 * `deps` identifica a consulta (ids, filtros, página): mudou, busca de novo.
 * `recarregar()` repete a mesma consulta mantendo os dados atuais na tela.
 * `ativo = false` adia a consulta (ex.: falta escolher um filtro obrigatório).
 */
export function useApi(funcao, deps, { ativo = true } = {}) {
  const funcaoAtual = useRef(funcao);
  const [versao, setVersao] = useState(0);
  const [estado, setEstado] = useState({ chave: null, consulta: null, dados: null, erro: null });
  const consulta = JSON.stringify(deps);
  const chave = `${consulta}#${versao}`;

  useEffect(() => {
    funcaoAtual.current = funcao;
  });

  useEffect(() => {
    if (!ativo) return undefined;
    let vigente = true;
    funcaoAtual.current().then(
      (dados) => vigente && setEstado({ chave, consulta, dados, erro: null }),
      (erro) => vigente && setEstado((anterior) => ({ chave, consulta, dados: anterior.consulta === consulta ? anterior.dados : null, erro })),
    );
    return () => {
      vigente = false;
    };
  }, [chave, consulta, ativo]);

  const recarregar = useCallback(() => setVersao((v) => v + 1), []);
  const mesmaConsulta = estado.consulta === consulta;

  return {
    dados: mesmaConsulta ? estado.dados : null,
    erro: estado.chave === chave ? estado.erro : null,
    carregando: ativo && estado.chave !== chave,
    recarregar,
  };
}
