import { useState } from 'react';
import { BarbeariaForm } from '../../components/BarbeariaForm/BarbeariaForm';
import { Button } from '../../components/Button/Button';
import { ConfirmDialog } from '../../components/ConfirmDialog/ConfirmDialog';
import { EmptyState } from '../../components/EmptyState/EmptyState';
import { ErrorMessage } from '../../components/ErrorMessage/ErrorMessage';
import { Input, Select } from '../../components/FormField/FormField';
import { Loading } from '../../components/Loading/Loading';
import { Modal } from '../../components/Modal/Modal';
import { Pagination } from '../../components/Pagination/Pagination';
import { StatusBadge } from '../../components/StatusBadge/StatusBadge';
import { Table } from '../../components/Table/Table';
import { useApi } from '../../hooks/useApi';
import { useDebounce } from '../../hooks/useDebounce';
import { useToast } from '../../hooks/useToast';
import { barbeariaService } from '../../services/barbeariaService';
import { adminService } from '../../services/dashboardService';
import { STATUS_BARBEARIA } from '../../utils/constantes';

/** Barbearias de toda a plataforma: suspensão, reativação e correção de dados (RF36). */
export function AdminBarbearias() {
  const toast = useToast();
  const [nome, setNome] = useState('');
  const [cidade, setCidade] = useState('');
  const [status, setStatus] = useState('');
  const [pagina, setPagina] = useState(0);
  const [acao, setAcao] = useState(null);
  const filtroNome = useDebounce(nome.trim(), 400);
  const filtroCidade = useDebounce(cidade.trim(), 400);
  const lista = useApi(
    () => adminService.barbearias({ nome: filtroNome, cidade: filtroCidade, status, page: pagina, size: 20 }),
    ['admin-barbearias', filtroNome, filtroCidade, status, pagina],
  );
  const filtro = (setter) => (e) => { setter(e.target.value); setPagina(0); };

  async function mudarStatus(motivo) {
    const suspender = acao.tipo === 'suspender';
    await barbeariaService.alterarStatus(acao.barbearia.id, suspender ? 'SUSPENSA' : 'ATIVA', motivo);
    toast.sucesso(suspender ? 'Barbearia suspensa.' : 'Barbearia reativada.');
    setAcao(null);
    lista.recarregar();
  }

  return (
    <div className="pilha">
      <div className="cabecalho-pagina">
        <div>
          <h1>Barbearias</h1>
          <p>Suspenda estabelecimentos irregulares ou corrija dados cadastrais.</p>
        </div>
      </div>
      <form className="filtros" role="search" aria-label="Filtrar barbearias" onSubmit={(e) => e.preventDefault()}>
        <Input rotulo="Nome" type="search" value={nome} onChange={filtro(setNome)} />
        <Input rotulo="Cidade" type="search" value={cidade} onChange={filtro(setCidade)} />
        <Select rotulo="Situação" value={status} vazio="Todas" onChange={filtro(setStatus)}
          opcoes={Object.entries(STATUS_BARBEARIA).map(([valor, rotulo]) => ({ valor, rotulo }))} />
      </form>
      {lista.carregando && !lista.dados && <Loading />}
      {lista.erro && <ErrorMessage erro={lista.erro} aoTentarNovamente={lista.recarregar} />}
      {lista.dados && lista.dados.conteudo.length === 0 && <EmptyState titulo="Nenhuma barbearia encontrada" />}
      {lista.dados && lista.dados.conteudo.length > 0 && (
        <>
          <Table
            legenda="Barbearias da plataforma"
            linhas={lista.dados.conteudo}
            colunas={[
              { chave: 'nome', titulo: 'Barbearia', render: (b) => <><strong>{b.nome}</strong><br /><span className="texto-secundario">{b.bairro} · {b.cidade}/{b.estado}</span></> },
              { chave: 'proprietario', titulo: 'Proprietário', render: (b) => <>{b.proprietarioNome}<br /><span className="texto-secundario">{b.proprietarioEmail}</span></> },
              { chave: 'status', titulo: 'Situação', render: (b) => <StatusBadge tipo="barbearia" status={b.status} /> },
              {
                chave: 'acoes', titulo: 'Ações', alinhar: 'direita',
                render: (b) => (
                  <div className="linha" style={{ justifyContent: 'flex-end' }}>
                    <Button tamanho="sm" variante="secundario" onClick={() => setAcao({ tipo: 'editar', barbearia: b })}>Editar</Button>
                    {b.status === 'SUSPENSA'
                      ? <Button tamanho="sm" variante="fantasma" onClick={() => setAcao({ tipo: 'reativar', barbearia: b })}>Reativar</Button>
                      : <Button tamanho="sm" variante="fantasma" onClick={() => setAcao({ tipo: 'suspender', barbearia: b })}>Suspender</Button>}
                  </div>
                ),
              },
            ]}
          />
          <Pagination pagina={lista.dados.pagina} totalPaginas={lista.dados.totalPaginas} aoMudar={setPagina} />
        </>
      )}

      <ConfirmDialog
        aberto={acao?.tipo === 'suspender'}
        titulo="Suspender barbearia"
        mensagem={`A ${acao?.barbearia.nome} sai da vitrine e deixa de receber agendamentos. Os agendamentos futuros são cancelados e os clientes veem o motivo informado.`}
        textoConfirmar="Suspender"
        pedirMotivo
        motivoObrigatorio
        rotuloMotivo="Motivo da suspensão"
        aoConfirmar={mudarStatus}
        aoCancelar={() => setAcao(null)}
      />
      <ConfirmDialog
        aberto={acao?.tipo === 'reativar'}
        titulo="Reativar barbearia"
        mensagem={`A ${acao?.barbearia.nome} volta a aparecer na vitrine.`}
        textoConfirmar="Reativar"
        variante="primario"
        aoConfirmar={() => mudarStatus()}
        aoCancelar={() => setAcao(null)}
      />
      <Modal aberto={acao?.tipo === 'editar'} titulo="Editar barbearia" largura="lg" aoFechar={() => setAcao(null)}>
        {acao?.tipo === 'editar' && (
          <EditarBarbearia id={acao.barbearia.id} aoSalvar={() => { toast.sucesso('Dados atualizados.'); setAcao(null); lista.recarregar(); }} aoCancelar={() => setAcao(null)} />
        )}
      </Modal>
    </div>
  );
}

function EditarBarbearia({ id, aoSalvar, aoCancelar }) {
  const { dados, carregando, erro, recarregar } = useApi(() => barbeariaService.detalhar(id), ['barbearia', id]);
  if (carregando && !dados) return <Loading compacto />;
  if (erro) return <ErrorMessage erro={erro} aoTentarNovamente={recarregar} />;
  if (!dados) return null;
  return (
    <BarbeariaForm
      barbearia={dados}
      aoCancelar={aoCancelar}
      aoSalvar={async (valores) => {
        await barbeariaService.atualizar(id, valores);
        aoSalvar();
      }}
    />
  );
}
