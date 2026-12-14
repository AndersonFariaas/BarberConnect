import { Alert } from '../../components/Alert/Alert';
import { Button } from '../../components/Button/Button';
import { Card } from '../../components/Card/Card';
import { ErrorMessage } from '../../components/ErrorMessage/ErrorMessage';
import { Input, Textarea } from '../../components/FormField/FormField';
import { Loading } from '../../components/Loading/Loading';
import { useApi } from '../../hooks/useApi';
import { useAuth } from '../../hooks/useAuth';
import { useForm } from '../../hooks/useForm';
import { useToast } from '../../hooks/useToast';
import { barbeiroService } from '../../services/barbeiroService';
import { usuarioService } from '../../services/usuarioService';
import { PERFIS } from '../../utils/constantes';
import { telefone as formatarTelefone } from '../../utils/formatadores';
import { obrigatorio, tamanhoMaximo, telefone, validar } from '../../utils/validadores';

const regrasPessoais = (v) => validar(v, { nome: [obrigatorio, (n) => tamanhoMaximo(n, 120)], telefone: [telefone] });

/** Perfil do usuário (RF05) e, para quem atende, o perfil profissional (RF20, RF21). */
export function Perfil() {
  const { usuario, recarregarUsuario } = useAuth();
  const toast = useToast();
  const form = useForm({ nome: usuario.nome, telefone: formatarTelefone(usuario.telefone) }, regrasPessoais);
  const { valores: v, erros, handleChange } = form;

  const salvar = form.handleSubmit(async (valores) => {
    await usuarioService.atualizarPerfil({ nome: valores.nome.trim(), telefone: valores.telefone.replace(/\D/g, '') || null });
    await recarregarUsuario();
    toast.sucesso('Dados atualizados.');
  });

  return (
    <div className="pilha">
      <div className="cabecalho-pagina">
        <div>
          <h1>Meu perfil</h1>
          <p>{PERFIS[usuario.role]}</p>
        </div>
        <Button variante="secundario" para="/alterar-senha">Alterar senha</Button>
      </div>
      <Card titulo="Dados pessoais">
        <form noValidate onSubmit={salvar} className="pilha">
          {form.erroGeral && <Alert tipo="erro">{form.erroGeral}</Alert>}
          <div className="campos-2">
            <Input rotulo="Nome" name="nome" value={v.nome} onChange={handleChange} erro={erros.nome} obrigatorio autoComplete="name" />
            <Input rotulo="Telefone" name="telefone" type="tel" inputMode="tel" value={v.telefone} onChange={handleChange} erro={erros.telefone} autoComplete="tel" placeholder="(11) 98765-4321" />
            <Input rotulo="E-mail" value={usuario.email} readOnly disabled dica="Para trocar o e-mail, fale com a administração." />
          </div>
          <div className="acoes-formulario"><Button type="submit" carregando={form.enviando}>Salvar</Button></div>
        </form>
      </Card>
      {(usuario.perfisBarbeiro ?? []).filter((p) => p.ativo).map((p) => <PerfilProfissional key={p.barbeiroId} perfil={p} />)}
    </div>
  );
}

function PerfilProfissional({ perfil }) {
  const { dados, carregando, erro, recarregar } = useApi(() => barbeiroService.detalhar(perfil.barbeiroId), ['barbeiro', perfil.barbeiroId]);
  return (
    <Card titulo={`Perfil profissional · ${perfil.barbeariaNome}`}>
      {carregando && !dados && <Loading compacto />}
      {erro && <ErrorMessage erro={erro} aoTentarNovamente={recarregar} />}
      {dados && <FormularioProfissional barbeiro={dados} />}
    </Card>
  );
}

function FormularioProfissional({ barbeiro }) {
  const toast = useToast();
  const form = useForm({ especialidade: barbeiro.especialidade ?? '', descricao: barbeiro.descricao ?? '' }, (v) =>
    validar(v, { especialidade: [(e) => tamanhoMaximo(e, 100)], descricao: [(d) => tamanhoMaximo(d, 500)] }));
  const { valores: v, erros, handleChange } = form;
  const salvar = form.handleSubmit(async (valores) => {
    await barbeiroService.atualizar(barbeiro.id, { especialidade: valores.especialidade.trim(), descricao: valores.descricao.trim() });
    toast.sucesso('Perfil profissional atualizado.');
  });
  const servicos = barbeiro.servicos.filter((s) => s.ativo);

  return (
    <form noValidate onSubmit={salvar} className="pilha">
      {form.erroGeral && <Alert tipo="erro">{form.erroGeral}</Alert>}
      <Input rotulo="Especialidade" name="especialidade" value={v.especialidade} onChange={handleChange} erro={erros.especialidade} maxLength={100} placeholder="Ex.: Degradê e barba" />
      <Textarea rotulo="Apresentação" name="descricao" value={v.descricao} onChange={handleChange} erro={erros.descricao} maxLength={500} dica="Aparece para os clientes na página da barbearia." />
      <div>
        <p style={{ fontWeight: 600, fontSize: 'var(--texto-sm)' }}>Serviços que você atende</p>
        <p className="texto-secundario">{servicos.length ? servicos.map((s) => s.nome).join(' · ') : 'Nenhum serviço associado. Fale com o proprietário.'}</p>
      </div>
      <div className="acoes-formulario"><Button type="submit" carregando={form.enviando}>Salvar perfil profissional</Button></div>
    </form>
  );
}
