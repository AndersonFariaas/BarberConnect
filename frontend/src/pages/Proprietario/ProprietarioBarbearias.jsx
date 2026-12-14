import { useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Alert } from '../../components/Alert/Alert';
import { BarbeariaForm } from '../../components/BarbeariaForm/BarbeariaForm';
import { Button } from '../../components/Button/Button';
import { Card } from '../../components/Card/Card';
import { ConfirmDialog } from '../../components/ConfirmDialog/ConfirmDialog';
import { ErrorMessage } from '../../components/ErrorMessage/ErrorMessage';
import { ImageUpload } from '../../components/ImageUpload/ImageUpload';
import { Loading } from '../../components/Loading/Loading';
import { Modal } from '../../components/Modal/Modal';
import { StatusBadge } from '../../components/StatusBadge/StatusBadge';
import { useProprietario } from '../../hooks/useProprietario';
import { useToast } from '../../hooks/useToast';
import { barbeariaService } from '../../services/barbeariaService';
import { telefone } from '../../utils/formatadores';
import { urlImagem } from '../../utils/imagem';
import styles from './Proprietario.module.css';

/** Cadastro e manutenção das barbearias do proprietário (RF07, RF08, RF11, RF12). */
export function ProprietarioBarbearias() {
  const { barbearias, carregando, erro, recarregar, selecionar } = useProprietario();
  const toast = useToast();
  const [params, setParams] = useSearchParams();
  const [editando, setEditando] = useState(null);
  const [mudandoStatus, setMudandoStatus] = useState(null);
  const criando = params.get('nova') === '1';

  async function criar(dados) {
    const nova = await barbeariaService.criar(dados);
    toast.sucesso('Barbearia cadastrada. Agora cadastre serviços, horários e a equipe.');
    setParams({});
    recarregar();
    selecionar(nova.id);
  }

  async function salvar(dados) {
    await barbeariaService.atualizar(editando.id, dados);
    toast.sucesso('Dados atualizados.');
    setEditando(null);
    recarregar();
  }

  async function alterarStatus() {
    const b = mudandoStatus;
    if (b.status === 'ATIVA') await barbeariaService.inativar(b.id);
    else await barbeariaService.alterarStatus(b.id, 'ATIVA');
    toast.sucesso(b.status === 'ATIVA' ? 'Barbearia inativada.' : 'Barbearia reativada.');
    setMudandoStatus(null);
    recarregar();
  }

  return (
    <div className="pilha">
      <div className="cabecalho-pagina">
        <div>
          <h1>Minhas barbearias</h1>
          <p>Dados de contato, endereço e imagem que aparecem para os clientes.</p>
        </div>
        <Button onClick={() => setParams({ nova: '1' })}>Nova barbearia</Button>
      </div>
      {carregando && <Loading />}
      {erro && <ErrorMessage erro={erro} aoTentarNovamente={recarregar} />}
      {!carregando && !erro && barbearias.length === 0 && (
        <Alert tipo="info">Você ainda não cadastrou nenhuma barbearia. Use o botão “Nova barbearia”.</Alert>
      )}
      {barbearias.map((b) => (
        <Card key={b.id} titulo={b.nome} acoes={<StatusBadge status={b.status} tipo="barbearia" />}>
          <div className={styles.cartaoBarbearia}>
            <div className="pilha">
              <p>{b.endereco.endereco}, {b.endereco.numero} — {b.endereco.bairro}, {b.endereco.cidade}/{b.endereco.estado}</p>
              <p className="texto-secundario">{telefone(b.telefone)}{b.email ? ` · ${b.email}` : ''}</p>
              {b.status === 'SUSPENSA' && (
                <Alert tipo="erro">Barbearia suspensa pela administração. Entre em contato para regularizar.</Alert>
              )}
              <div className="linha">
                <Button variante="secundario" tamanho="sm" onClick={() => setEditando(b)}>Editar dados</Button>
                {b.status === 'ATIVA' && <Button variante="fantasma" tamanho="sm" para={`/barbearias/${b.id}`}>Página pública</Button>}
                {b.status !== 'SUSPENSA' && (
                  <Button variante={b.status === 'ATIVA' ? 'fantasma' : 'primario'} tamanho="sm" onClick={() => setMudandoStatus(b)}>
                    {b.status === 'ATIVA' ? 'Inativar' : 'Reativar'}
                  </Button>
                )}
              </div>
            </div>
            <hr />
            <ImageUpload
              imagemAtual={urlImagem(b.imagem)}
              aoEnviar={async (arquivo) => {
                await barbeariaService.enviarImagem(b.id, arquivo);
                toast.sucesso('Imagem atualizada.');
                recarregar();
              }}
            />
          </div>
        </Card>
      ))}

      <Modal aberto={criando} titulo="Nova barbearia" largura="lg" aoFechar={() => setParams({})}>
        {criando && <BarbeariaForm aoSalvar={criar} aoCancelar={() => setParams({})} textoSalvar="Cadastrar" />}
      </Modal>
      <Modal aberto={Boolean(editando)} titulo="Editar barbearia" largura="lg" aoFechar={() => setEditando(null)}>
        {editando && <BarbeariaForm barbearia={editando} aoSalvar={salvar} aoCancelar={() => setEditando(null)} />}
      </Modal>
      <ConfirmDialog
        aberto={Boolean(mudandoStatus)}
        titulo={mudandoStatus?.status === 'ATIVA' ? 'Inativar barbearia' : 'Reativar barbearia'}
        mensagem={mudandoStatus?.status === 'ATIVA'
          ? `A ${mudandoStatus?.nome} deixa de aparecer na pesquisa e não recebe novos agendamentos. Só é possível inativar sem agendamentos futuros.`
          : `A ${mudandoStatus?.nome} volta a aparecer na pesquisa.`}
        textoConfirmar={mudandoStatus?.status === 'ATIVA' ? 'Inativar' : 'Reativar'}
        variante={mudandoStatus?.status === 'ATIVA' ? 'perigo' : 'primario'}
        aoConfirmar={alterarStatus}
        aoCancelar={() => setMudandoStatus(null)}
      />
    </div>
  );
}
