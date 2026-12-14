import { useState } from 'react';
import { Alert } from '../../components/Alert/Alert';
import { Button } from '../../components/Button/Button';
import { Card } from '../../components/Card/Card';
import { ConfirmDialog } from '../../components/ConfirmDialog/ConfirmDialog';
import { EmptyState } from '../../components/EmptyState/EmptyState';
import { ErrorMessage } from '../../components/ErrorMessage/ErrorMessage';
import { Checkbox, Input, Textarea } from '../../components/FormField/FormField';
import { Loading } from '../../components/Loading/Loading';
import { Modal } from '../../components/Modal/Modal';
import { StatusBadge } from '../../components/StatusBadge/StatusBadge';
import { Table } from '../../components/Table/Table';
import { useApi } from '../../hooks/useApi';
import { useForm } from '../../hooks/useForm';
import { useToast } from '../../hooks/useToast';
import { barbeiroService } from '../../services/barbeiroService';
import { servicoService } from '../../services/servicoService';
import { email, obrigatorio, senhaForte, tamanhoMaximo, telefone, validar } from '../../utils/validadores';
import { AreaProprietario } from './AreaProprietario';
import styles from './Proprietario.module.css';

/** Equipe da barbearia (RF20, RF21). */
export function ProprietarioBarbeiros() {
  return (
    <AreaProprietario titulo="Barbeiros" descricao="Cadastre a equipe e defina os serviços de cada profissional.">
      {(atual) => <Conteudo barbeariaId={atual.id} />}
    </AreaProprietario>
  );
}

function Conteudo({ barbeariaId }) {
  const toast = useToast();
  const lista = useApi(() => barbeiroService.listar(barbeariaId, true), ['barbeiros', barbeariaId, 'todos']);
  const servicos = useApi(() => servicoService.listar(barbeariaId), ['servicos', barbeariaId]);
  const [modal, setModal] = useState(null);
  const [desativando, setDesativando] = useState(null);

  async function desativar() {
    await barbeiroService.desativar(desativando.id);
    toast.sucesso(`${desativando.nome} foi desativado(a).`);
    setDesativando(null);
    lista.recarregar();
  }

  async function reativar(b) {
    try {
      await barbeiroService.atualizar(b.id, { ativo: true });
      toast.sucesso(`${b.nome} foi reativado(a).`);
      lista.recarregar();
    } catch (e) {
      toast.erro(e.mensagem);
    }
  }

  function aoSalvar() {
    setModal(null);
    lista.recarregar();
  }

  if (lista.carregando && !lista.dados) return <Loading />;
  if (lista.erro) return <ErrorMessage erro={lista.erro} aoTentarNovamente={lista.recarregar} />;
  const barbeiros = lista.dados ?? [];
  const jaAtende = barbeiros.some((b) => b.proprietario);

  return (
    <>
      <div className="linha"><Button onClick={() => setModal({ tipo: 'novo' })}>Adicionar barbeiro</Button></div>
      {servicos.dados?.length === 0 && (
        <Alert tipo="info">Cadastre os serviços antes, para associá-los aos barbeiros.</Alert>
      )}
      <Card titulo="Equipe">
        {barbeiros.length === 0 ? (
          <EmptyState titulo="Nenhum barbeiro cadastrado" descricao="Adicione os profissionais que atendem na barbearia. Se você também atende, vincule-se como barbeiro." />
        ) : (
          <Table
            legenda="Barbeiros da barbearia"
            linhas={barbeiros}
            colunas={[
              { chave: 'nome', titulo: 'Nome', render: (b) => <>{b.nome}{b.proprietario && <span className="texto-secundario"> (você)</span>}</> },
              { chave: 'especialidade', titulo: 'Especialidade', render: (b) => b.especialidade || '—' },
              { chave: 'servicos', titulo: 'Serviços', render: (b) => b.servicos.filter((s) => s.ativo).map((s) => s.nome).join(', ') || 'Nenhum' },
              { chave: 'ativo', titulo: 'Situação', render: (b) => <StatusBadge tipo="ativo" status={b.ativo} /> },
              {
                chave: 'acoes', titulo: 'Ações', alinhar: 'direita',
                render: (b) => (
                  <div className="linha" style={{ justifyContent: 'flex-end' }}>
                    <Button tamanho="sm" variante="secundario" onClick={() => setModal({ tipo: 'editar', barbeiro: b })}>Editar</Button>
                    {b.ativo
                      ? <Button tamanho="sm" variante="fantasma" onClick={() => setDesativando(b)}>Desativar</Button>
                      : <Button tamanho="sm" variante="fantasma" onClick={() => reativar(b)}>Reativar</Button>}
                  </div>
                ),
              },
            ]}
          />
        )}
      </Card>

      <Modal aberto={Boolean(modal)} titulo={modal?.tipo === 'novo' ? 'Adicionar barbeiro' : `Editar ${modal?.barbeiro?.nome ?? ''}`} largura="lg" aoFechar={() => setModal(null)}>
        {modal && (
          <FormularioBarbeiro
            barbeariaId={barbeariaId}
            barbeiro={modal.barbeiro}
            servicos={servicos.dados ?? []}
            podeVincularProprietario={!jaAtende}
            aoSalvar={aoSalvar}
            aoCancelar={() => setModal(null)}
          />
        )}
      </Modal>
      <ConfirmDialog
        aberto={Boolean(desativando)}
        titulo="Desativar barbeiro"
        mensagem={`${desativando?.nome} deixará de receber agendamentos. Só é possível desativar sem atendimentos futuros marcados.`}
        textoConfirmar="Desativar"
        aoConfirmar={desativar}
        aoCancelar={() => setDesativando(null)}
      />
    </>
  );
}

function regras(v) {
  const novoUsuario = v.novo && !v.vincularProprietario;
  return validar(v, {
    ...(novoUsuario ? {
      nome: [obrigatorio, (n) => tamanhoMaximo(n, 120)],
      email: [obrigatorio, email, (e) => tamanhoMaximo(e, 160)],
      telefone: [obrigatorio, telefone],
      senhaProvisoria: [obrigatorio, senhaForte],
    } : {}),
    especialidade: [(e) => tamanhoMaximo(e, 100)],
    descricao: [(d) => tamanhoMaximo(d, 500)],
  });
}

function FormularioBarbeiro({ barbeariaId, barbeiro, servicos, podeVincularProprietario, aoSalvar, aoCancelar }) {
  const toast = useToast();
  const novo = !barbeiro;
  const form = useForm({
    novo,
    vincularProprietario: false,
    nome: '', email: '', telefone: '', senhaProvisoria: '',
    especialidade: barbeiro?.especialidade ?? '',
    descricao: barbeiro?.descricao ?? '',
    servicoIds: barbeiro ? barbeiro.servicos.filter((s) => s.ativo).map((s) => s.id) : [],
  }, regras);
  const { valores: v, erros, handleChange } = form;

  function alternarServico(id) {
    form.definir('servicoIds', v.servicoIds.includes(id) ? v.servicoIds.filter((s) => s !== id) : [...v.servicoIds, id]);
  }

  const enviar = form.handleSubmit(async (valores) => {
    const comum = {
      especialidade: valores.especialidade.trim(),
      descricao: valores.descricao.trim(),
      servicoIds: valores.servicoIds,
    };
    if (novo) {
      await barbeiroService.criar({
        barbeariaId,
        vincularProprietario: valores.vincularProprietario,
        ...(valores.vincularProprietario ? {} : {
          nome: valores.nome.trim(), email: valores.email.trim(), telefone: valores.telefone.trim(), senhaProvisoria: valores.senhaProvisoria,
        }),
        ...comum,
      });
      toast.sucesso(valores.vincularProprietario ? 'Você agora também atende como barbeiro.' : 'Barbeiro cadastrado. Informe a ele o e-mail e a senha provisória.');
    } else {
      await barbeiroService.atualizar(barbeiro.id, comum);
      toast.sucesso('Barbeiro atualizado.');
    }
    aoSalvar();
  });

  return (
    <form noValidate onSubmit={enviar} className="pilha">
      {form.erroGeral && <Alert tipo="erro">{form.erroGeral}</Alert>}
      {novo && podeVincularProprietario && (
        <Checkbox rotulo="Eu mesmo(a) atendo como barbeiro nesta barbearia" name="vincularProprietario" checked={v.vincularProprietario} onChange={handleChange} />
      )}
      {novo && !v.vincularProprietario && (
        <>
          <div className="campos-2">
            <Input rotulo="Nome" name="nome" value={v.nome} onChange={handleChange} erro={erros.nome} obrigatorio maxLength={120} />
            <Input rotulo="E-mail de acesso" name="email" type="email" value={v.email} onChange={handleChange} erro={erros.email} obrigatorio />
            <Input rotulo="Telefone" name="telefone" type="tel" value={v.telefone} onChange={handleChange} erro={erros.telefone} obrigatorio />
            <Input
              rotulo="Senha provisória" name="senhaProvisoria" type="password" autoComplete="new-password"
              value={v.senhaProvisoria} onChange={handleChange} erro={erros.senhaProvisoria} obrigatorio
              dica="O barbeiro troca no primeiro acesso. Mínimo de 8 caracteres, com letras e números."
            />
          </div>
        </>
      )}
      <Input rotulo="Especialidade" name="especialidade" value={v.especialidade} onChange={handleChange} erro={erros.especialidade} maxLength={100} />
      <Textarea rotulo="Apresentação" name="descricao" value={v.descricao} onChange={handleChange} erro={erros.descricao} maxLength={500} />
      <fieldset className={styles.servicos}>
        <legend>Serviços que atende</legend>
        {servicos.length === 0 && <p className="texto-secundario">Nenhum serviço ativo cadastrado.</p>}
        {servicos.map((s) => (
          <Checkbox key={s.id} rotulo={s.nome} checked={v.servicoIds.includes(s.id)} onChange={() => alternarServico(s.id)} />
        ))}
      </fieldset>
      <div className="acoes-formulario">
        <Button variante="secundario" onClick={aoCancelar}>Cancelar</Button>
        <Button type="submit" carregando={form.enviando}>{novo ? 'Cadastrar' : 'Salvar'}</Button>
      </div>
    </form>
  );
}
