import { useEffect, useRef, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { BarbeariaCard } from '../../components/BarbeariaCard/BarbeariaCard';
import { Button } from '../../components/Button/Button';
import { EmptyState } from '../../components/EmptyState/EmptyState';
import { ErrorMessage } from '../../components/ErrorMessage/ErrorMessage';
import { Input, Select } from '../../components/FormField/FormField';
import { Loading } from '../../components/Loading/Loading';
import { Pagination } from '../../components/Pagination/Pagination';
import { useApi } from '../../hooks/useApi';
import { barbeariaService } from '../../services/barbeariaService';

const POR_PAGINA = 12;

/** Pesquisa de barbearias (RF09). Os filtros ficam na URL, então a busca pode ser compartilhada. */
export function Barbearias() {
  const [params, setParams] = useSearchParams();
  const filtros = {
    nome: params.get('nome') ?? '',
    cidade: params.get('cidade') ?? '',
    bairro: params.get('bairro') ?? '',
    servico: params.get('servico') ?? '',
    page: Math.max(Number(params.get('pagina') ?? 1) - 1, 0),
  };
  const [nome, setNome] = useState(filtros.nome);
  const espera = useRef(null);
  useEffect(() => () => clearTimeout(espera.current), []);

  const opcoes = useApi(() => barbeariaService.filtros(), ['filtros']);
  const resultado = useApi(() => barbeariaService.pesquisar({ ...filtros, size: POR_PAGINA }), ['busca', filtros]);

  function atualizar(mudancas, manterPagina = false) {
    setParams((atuais) => {
      const novos = new URLSearchParams(atuais);
      for (const [chave, valor] of Object.entries(mudancas)) {
        if (valor) novos.set(chave, valor);
        else novos.delete(chave);
      }
      if (!manterPagina) novos.delete('pagina');
      return novos;
    }, { replace: true });
  }

  function digitarNome(valor) {
    setNome(valor);
    clearTimeout(espera.current);
    espera.current = setTimeout(() => atualizar({ nome: valor.trim() }), 400);
  }

  const bairros = (opcoes.dados?.bairros ?? []).filter((b) => !filtros.cidade || b.cidade === filtros.cidade);
  const temFiltro = filtros.nome || filtros.cidade || filtros.bairro || filtros.servico;
  const dados = resultado.dados;

  return (
    <div className="pagina container">
      <div className="cabecalho-pagina">
        <div>
          <h1>Encontre uma barbearia</h1>
          <p>Filtre por nome, cidade, bairro ou serviço.</p>
        </div>
      </div>

      <form className="filtros" role="search" onSubmit={(e) => e.preventDefault()} aria-label="Filtros da pesquisa">
        <Input rotulo="Nome" type="search" value={nome} onChange={(e) => digitarNome(e.target.value)} placeholder="Ex.: Navalha" maxLength={120} />
        <Select
          rotulo="Cidade" value={filtros.cidade} vazio="Todas"
          onChange={(e) => atualizar({ cidade: e.target.value, bairro: '' })}
          opcoes={(opcoes.dados?.cidades ?? []).map((c) => ({ valor: c, rotulo: c }))}
        />
        <Select
          rotulo="Bairro" value={filtros.bairro} vazio="Todos"
          onChange={(e) => atualizar({ bairro: e.target.value })}
          opcoes={bairros.map((b) => ({ valor: b.bairro, rotulo: filtros.cidade ? b.bairro : `${b.bairro} (${b.cidade})` }))}
        />
        <Select
          rotulo="Serviço" value={filtros.servico} vazio="Todos"
          onChange={(e) => atualizar({ servico: e.target.value })}
          opcoes={(opcoes.dados?.servicos ?? []).map((s) => ({ valor: s, rotulo: s }))}
        />
        {temFiltro && (
          <Button variante="fantasma" onClick={() => { setNome(''); setParams({}, { replace: true }); }}>Limpar filtros</Button>
        )}
      </form>

      <p className="sr-only" aria-live="polite">
        {dados && !resultado.carregando ? `${dados.totalElementos} barbearia(s) encontrada(s).` : ''}
      </p>
      {resultado.carregando && !dados && <Loading texto="Buscando barbearias…" />}
      {resultado.erro && <ErrorMessage erro={resultado.erro} aoTentarNovamente={resultado.recarregar} />}
      {dados && dados.conteudo.length === 0 && (
        <EmptyState
          titulo="Nenhuma barbearia encontrada"
          descricao={temFiltro ? 'Tente remover algum filtro ou buscar por outro nome.' : 'Ainda não há barbearias cadastradas.'}
        />
      )}
      {dados && dados.conteudo.length > 0 && (
        <>
          <p className="texto-secundario" style={{ marginBottom: 'var(--esp-4)' }}>
            {dados.totalElementos} {dados.totalElementos === 1 ? 'barbearia encontrada' : 'barbearias encontradas'}
          </p>
          <div className="grade" aria-busy={resultado.carregando}>
            {dados.conteudo.map((b) => <BarbeariaCard key={b.id} barbearia={b} />)}
          </div>
          <Pagination
            pagina={dados.pagina}
            totalPaginas={dados.totalPaginas}
            aoMudar={(p) => { atualizar({ pagina: p > 0 ? String(p + 1) : '' }, true); window.scrollTo(0, 0); }}
          />
        </>
      )}
    </div>
  );
}
