import { useState } from 'react';
import { Alert } from '../../components/Alert/Alert';
import { Button } from '../../components/Button/Button';
import { Card } from '../../components/Card/Card';
import { ConfirmDialog } from '../../components/ConfirmDialog/ConfirmDialog';
import { EmptyState } from '../../components/EmptyState/EmptyState';
import { ErrorMessage } from '../../components/ErrorMessage/ErrorMessage';
import { Input, Textarea } from '../../components/FormField/FormField';
import { Loading } from '../../components/Loading/Loading';
import { Modal } from '../../components/Modal/Modal';
import { StatusBadge } from '../../components/StatusBadge/StatusBadge';
import { Table } from '../../components/Table/Table';
import { useApi } from '../../hooks/useApi';
import { useForm } from '../../hooks/useForm';
import { useToast } from '../../hooks/useToast';
import { servicoService } from '../../services/servicoService';
import { duracao, moeda } from '../../utils/formatadores';
import { duracaoServico, obrigatorio, preco, tamanhoMaximo, validar } from '../../utils/validadores';
import { AreaProprietario } from './AreaProprietario';

/** Serviços da barbearia: nome, preço e duração (RF22). */
export function ProprietarioServicos() {
  return (
    <AreaProprietario titulo="Serviços" descricao="Preço e duração definem os horários oferecidos aos clientes.">
      {(atual) => <Conteudo barbeariaId={atual.id} />}
    </AreaProprietario>
  );
}

function Conteudo({ barbeariaId }) {
  const toast = useToast();
  const lista = useApi(() => servicoService.listar(barbeariaId, { incluirInativos: true }), ['servicos', barbeariaId, 'todos']);
  const [editando, setEditando] = useState(null);
  const [desativando, setDesativando] = useState(null);

  async function desativar() {
    await servicoService.desativar(desativando.id);
    toast.sucesso('Serviço desativado. Agendamentos já marcados continuam valendo.');
    setDesativando(null);
    lista.recarregar();
  }

  if (lista.carregando && !lista.dados) return <Loading />;
  if (lista.erro) return <ErrorMessage erro={lista.erro} aoTentarNovamente={lista.recarregar} />;
  const servicos = lista.dados ?? [];

  return (
    <>
      <div className="linha"><Button onClick={() => setEditando({})}>Novo serviço</Button></div>
      <Card titulo="Catálogo">
        {servicos.length === 0 ? (
          <EmptyState titulo="Nenhum serviço cadastrado" descricao="Cadastre ao menos um serviço para abrir a agenda online." />
        ) : (
          <Table
            legenda="Serviços da barbearia"
            linhas={servicos}
            colunas={[
              { chave: 'nome', titulo: 'Serviço', render: (s) => <><strong>{s.nome}</strong>{s.descricao && <><br /><span className="texto-secundario">{s.descricao}</span></>}</> },
              { chave: 'preco', titulo: 'Preço', render: (s) => moeda(s.preco) },
              { chave: 'duracao', titulo: 'Duração', render: (s) => duracao(s.duracaoMinutos) },
              { chave: 'ativo', titulo: 'Situação', render: (s) => <StatusBadge tipo="ativo" status={s.ativo} /> },
              {
                chave: 'acoes', titulo: 'Ações', alinhar: 'direita',
                render: (s) => (
                  <div className="linha" style={{ justifyContent: 'flex-end' }}>
                    <Button tamanho="sm" variante="secundario" onClick={() => setEditando(s)}>Editar</Button>
                    {s.ativo && <Button tamanho="sm" variante="fantasma" onClick={() => setDesativando(s)}>Desativar</Button>}
                  </div>
                ),
              },
            ]}
          />
        )}
      </Card>
      <Modal aberto={Boolean(editando)} titulo={editando?.id ? 'Editar serviço' : 'Novo serviço'} aoFechar={() => setEditando(null)}>
        {editando && (
          <FormularioServico
            barbeariaId={barbeariaId}
            servico={editando.id ? editando : null}
            aoSalvar={() => { setEditando(null); lista.recarregar(); }}
            aoCancelar={() => setEditando(null)}
          />
        )}
      </Modal>
      <ConfirmDialog
        aberto={Boolean(desativando)}
        titulo="Desativar serviço"
        mensagem={`${desativando?.nome} deixa de ser oferecido para novos agendamentos.`}
        textoConfirmar="Desativar"
        aoConfirmar={desativar}
        aoCancelar={() => setDesativando(null)}
      />
    </>
  );
}

const regras = (v) => validar(v, {
  nome: [obrigatorio, (n) => tamanhoMaximo(n, 100)],
  descricao: [(d) => tamanhoMaximo(d, 500)],
  preco: [obrigatorio, preco],
  duracaoMinutos: [obrigatorio, duracaoServico],
});

function FormularioServico({ barbeariaId, servico, aoSalvar, aoCancelar }) {
  const toast = useToast();
  const form = useForm({
    nome: servico?.nome ?? '',
    descricao: servico?.descricao ?? '',
    preco: servico ? String(servico.preco).replace('.', ',') : '',
    duracaoMinutos: servico ? String(servico.duracaoMinutos) : '30',
    ativo: servico?.ativo ?? true,
  }, regras);
  const { valores: v, erros, handleChange } = form;

  const enviar = form.handleSubmit(async (valores) => {
    const dados = {
      barbeariaId,
      nome: valores.nome.trim(),
      descricao: valores.descricao.trim() || null,
      preco: Number(String(valores.preco).replace(',', '.')),
      duracaoMinutos: Number(valores.duracaoMinutos),
      ativo: valores.ativo,
    };
    if (servico) await servicoService.atualizar(servico.id, dados);
    else await servicoService.criar(dados);
    toast.sucesso(servico ? 'Serviço atualizado.' : 'Serviço cadastrado.');
    aoSalvar();
  });

  return (
    <form noValidate onSubmit={enviar} className="pilha">
      {form.erroGeral && <Alert tipo="erro">{form.erroGeral}</Alert>}
      <Input rotulo="Nome" name="nome" value={v.nome} onChange={handleChange} erro={erros.nome} obrigatorio maxLength={100} data-autofocus />
      <Textarea rotulo="Descrição" name="descricao" value={v.descricao} onChange={handleChange} erro={erros.descricao} maxLength={500} />
      <div className="campos-2">
        <Input rotulo="Preço (R$)" name="preco" inputMode="decimal" value={v.preco} onChange={handleChange} erro={erros.preco} obrigatorio placeholder="45,00" />
        <Input rotulo="Duração (minutos)" name="duracaoMinutos" type="number" min="10" max="240" step="5" value={v.duracaoMinutos} onChange={handleChange} erro={erros.duracaoMinutos} obrigatorio dica="De 10 a 240, em múltiplos de 5." />
      </div>
      {servico && !servico.ativo && (
        <label className="linha"><input type="checkbox" name="ativo" checked={v.ativo} onChange={handleChange} /> Reativar este serviço</label>
      )}
      <div className="acoes-formulario">
        <Button variante="secundario" onClick={aoCancelar}>Cancelar</Button>
        <Button type="submit" carregando={form.enviando}>Salvar</Button>
      </div>
    </form>
  );
}
