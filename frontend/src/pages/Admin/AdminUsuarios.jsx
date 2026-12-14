import { useState } from 'react';
import { Alert } from '../../components/Alert/Alert';
import { Button } from '../../components/Button/Button';
import { ConfirmDialog } from '../../components/ConfirmDialog/ConfirmDialog';
import { EmptyState } from '../../components/EmptyState/EmptyState';
import { ErrorMessage } from '../../components/ErrorMessage/ErrorMessage';
import { Checkbox, Input, Select } from '../../components/FormField/FormField';
import { Loading } from '../../components/Loading/Loading';
import { Modal } from '../../components/Modal/Modal';
import { Pagination } from '../../components/Pagination/Pagination';
import { StatusBadge } from '../../components/StatusBadge/StatusBadge';
import { Table } from '../../components/Table/Table';
import { useApi } from '../../hooks/useApi';
import { useAuth } from '../../hooks/useAuth';
import { useDebounce } from '../../hooks/useDebounce';
import { useForm } from '../../hooks/useForm';
import { useToast } from '../../hooks/useToast';
import { usuarioService } from '../../services/usuarioService';
import { PERFIS } from '../../utils/constantes';
import { dataDoInstante, telefone as formatarTelefone } from '../../utils/formatadores';
import { email, obrigatorio, senhaForte, tamanhoMaximo, telefone, validar } from '../../utils/validadores';

const OPCOES_PERFIL = Object.entries(PERFIS).map(([valor, rotulo]) => ({ valor, rotulo }));

/** Gestão de usuários pela administração (RF04, RF35). */
export function AdminUsuarios() {
  const { usuario: eu } = useAuth();
  const toast = useToast();
  const [busca, setBusca] = useState('');
  const [role, setRole] = useState('');
  const [ativo, setAtivo] = useState('');
  const [pagina, setPagina] = useState(0);
  const [modal, setModal] = useState(null);
  const [desativando, setDesativando] = useState(null);
  const termo = useDebounce(busca.trim(), 400);
  const lista = useApi(
    () => usuarioService.listar({ busca: termo, role, ativo, page: pagina, size: 20 }),
    ['usuarios', termo, role, ativo, pagina],
  );

  async function desativar() {
    await usuarioService.desativar(desativando.id);
    toast.sucesso(`${desativando.nome} foi desativado(a).`);
    setDesativando(null);
    lista.recarregar();
  }

  function fecharESalvar(mensagem) {
    toast.sucesso(mensagem);
    setModal(null);
    lista.recarregar();
  }

  const filtro = (setter) => (e) => { setter(e.target.value); setPagina(0); };

  return (
    <div className="pilha">
      <div className="cabecalho-pagina">
        <div>
          <h1>Usuários</h1>
          <p>Barbeiros são cadastrados pelo proprietário, na tela da barbearia.</p>
        </div>
        <Button onClick={() => setModal({ tipo: 'novo' })}>Novo usuário</Button>
      </div>
      <form className="filtros" role="search" aria-label="Filtrar usuários" onSubmit={(e) => e.preventDefault()}>
        <Input rotulo="Nome ou e-mail" type="search" value={busca} onChange={filtro(setBusca)} />
        <Select rotulo="Perfil" value={role} vazio="Todos" onChange={filtro(setRole)} opcoes={OPCOES_PERFIL} />
        <Select rotulo="Situação" value={ativo} vazio="Todas" onChange={filtro(setAtivo)}
          opcoes={[{ valor: 'true', rotulo: 'Ativos' }, { valor: 'false', rotulo: 'Inativos' }]} />
      </form>
      {lista.carregando && !lista.dados && <Loading />}
      {lista.erro && <ErrorMessage erro={lista.erro} aoTentarNovamente={lista.recarregar} />}
      {lista.dados && lista.dados.conteudo.length === 0 && <EmptyState titulo="Nenhum usuário encontrado" />}
      {lista.dados && lista.dados.conteudo.length > 0 && (
        <>
          <Table
            legenda="Usuários"
            linhas={lista.dados.conteudo}
            colunas={[
              {
                chave: 'nome', titulo: 'Nome',
                render: (u) => (
                  <>
                    <strong>{u.nome}</strong><br />
                    <span className="texto-secundario">{u.email}{u.telefone ? ` · ${formatarTelefone(u.telefone)}` : ''}</span>
                  </>
                ),
              },
              { chave: 'role', titulo: 'Perfil', render: (u) => PERFIS[u.role] },
              { chave: 'ativo', titulo: 'Situação', render: (u) => <StatusBadge tipo="ativo" status={u.ativo} /> },
              { chave: 'dataCriacao', titulo: 'Cadastro', render: (u) => dataDoInstante(u.dataCriacao) },
              {
                chave: 'acoes', titulo: 'Ações', alinhar: 'direita',
                render: (u) => (
                  <div className="linha" style={{ justifyContent: 'flex-end' }}>
                    <Button tamanho="sm" variante="secundario" onClick={() => setModal({ tipo: 'editar', usuario: u })}>Editar</Button>
                    <Button tamanho="sm" variante="fantasma" onClick={() => setModal({ tipo: 'senha', usuario: u })}>Senha provisória</Button>
                    {u.ativo && u.id !== eu.id && <Button tamanho="sm" variante="fantasma" onClick={() => setDesativando(u)}>Desativar</Button>}
                  </div>
                ),
              },
            ]}
          />
          <Pagination pagina={lista.dados.pagina} totalPaginas={lista.dados.totalPaginas} aoMudar={setPagina} />
        </>
      )}

      <Modal aberto={modal?.tipo === 'novo' || modal?.tipo === 'editar'} titulo={modal?.tipo === 'novo' ? 'Novo usuário' : 'Editar usuário'} aoFechar={() => setModal(null)}>
        {(modal?.tipo === 'novo' || modal?.tipo === 'editar') && (
          <FormularioUsuario usuario={modal.usuario} ehVoceMesmo={modal.usuario?.id === eu.id} aoSalvar={fecharESalvar} aoCancelar={() => setModal(null)} />
        )}
      </Modal>
      <Modal aberto={modal?.tipo === 'senha'} titulo="Definir senha provisória" aoFechar={() => setModal(null)}>
        {modal?.tipo === 'senha' && <FormularioSenha usuario={modal.usuario} aoSalvar={fecharESalvar} aoCancelar={() => setModal(null)} />}
      </Modal>
      <ConfirmDialog
        aberto={Boolean(desativando)}
        titulo="Desativar usuário"
        mensagem={`${desativando?.nome} não poderá mais entrar. Os dados e o histórico são mantidos e a conta pode ser reativada.`}
        textoConfirmar="Desativar"
        aoConfirmar={desativar}
        aoCancelar={() => setDesativando(null)}
      />
    </div>
  );
}

function FormularioUsuario({ usuario, ehVoceMesmo, aoSalvar, aoCancelar }) {
  const novo = !usuario;
  const form = useForm({
    nome: usuario?.nome ?? '', email: usuario?.email ?? '', telefone: usuario?.telefone ?? '',
    role: 'CLIENTE', senhaProvisoria: '', ativo: usuario?.ativo ?? true,
  }, (v) => validar(v, {
    nome: [obrigatorio, (n) => tamanhoMaximo(n, 120)],
    email: [obrigatorio, email, (e) => tamanhoMaximo(e, 160)],
    telefone: [telefone],
    ...(novo ? { senhaProvisoria: [obrigatorio, senhaForte] } : {}),
  }));
  const { valores: v, erros, handleChange } = form;

  const enviar = form.handleSubmit(async (valores) => {
    const base = { nome: valores.nome.trim(), email: valores.email.trim(), telefone: valores.telefone.trim() || null };
    if (novo) {
      await usuarioService.criar({ ...base, role: valores.role, senhaProvisoria: valores.senhaProvisoria });
      aoSalvar('Usuário criado. Ele deverá trocar a senha no primeiro acesso.');
    } else {
      await usuarioService.atualizar(usuario.id, { ...base, ativo: valores.ativo });
      aoSalvar('Usuário atualizado.');
    }
  });

  return (
    <form noValidate onSubmit={enviar} className="pilha">
      {form.erroGeral && <Alert tipo="erro">{form.erroGeral}</Alert>}
      <Input rotulo="Nome" name="nome" value={v.nome} onChange={handleChange} erro={erros.nome} obrigatorio data-autofocus />
      <Input rotulo="E-mail" name="email" type="email" value={v.email} onChange={handleChange} erro={erros.email} obrigatorio />
      <Input rotulo="Telefone" name="telefone" type="tel" value={v.telefone} onChange={handleChange} erro={erros.telefone} />
      {novo ? (
        <>
          <Select rotulo="Perfil" name="role" value={v.role} onChange={handleChange} opcoes={OPCOES_PERFIL.filter((o) => o.valor !== 'BARBEIRO')} />
          <Input rotulo="Senha provisória" name="senhaProvisoria" type="password" autoComplete="new-password" value={v.senhaProvisoria} onChange={handleChange} erro={erros.senhaProvisoria} obrigatorio dica="Será trocada pelo usuário no primeiro acesso." />
        </>
      ) : (
        <>
          <p className="texto-secundario">Perfil: {PERFIS[usuario.role]} (não pode ser alterado).</p>
          {!ehVoceMesmo && <Checkbox rotulo="Conta ativa" name="ativo" checked={v.ativo} onChange={handleChange} />}
        </>
      )}
      <div className="acoes-formulario">
        <Button variante="secundario" onClick={aoCancelar}>Cancelar</Button>
        <Button type="submit" carregando={form.enviando}>Salvar</Button>
      </div>
    </form>
  );
}

function FormularioSenha({ usuario, aoSalvar, aoCancelar }) {
  const form = useForm({ senhaProvisoria: '' }, (v) => validar(v, { senhaProvisoria: [obrigatorio, senhaForte] }));
  const enviar = form.handleSubmit(async ({ senhaProvisoria }) => {
    await usuarioService.definirSenhaProvisoria(usuario.id, senhaProvisoria);
    aoSalvar(`Senha provisória definida para ${usuario.nome}. Ele deverá trocá-la no próximo acesso.`);
  });
  return (
    <form noValidate onSubmit={enviar} className="pilha">
      <p>Use quando {usuario.nome} esquecer a senha. Informe a nova senha a ele(a) por um canal seguro.</p>
      {form.erroGeral && <Alert tipo="erro">{form.erroGeral}</Alert>}
      <Input rotulo="Nova senha provisória" name="senhaProvisoria" type="password" autoComplete="new-password" value={form.valores.senhaProvisoria} onChange={form.handleChange} erro={form.erros.senhaProvisoria} obrigatorio data-autofocus />
      <div className="acoes-formulario">
        <Button variante="secundario" onClick={aoCancelar}>Cancelar</Button>
        <Button type="submit" carregando={form.enviando}>Definir senha</Button>
      </div>
    </form>
  );
}
