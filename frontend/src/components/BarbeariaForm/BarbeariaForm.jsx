import { useForm } from '../../hooks/useForm';
import { UFS } from '../../utils/constantes';
import { cep, email, obrigatorio, tamanhoMaximo, telefone, uf, validar } from '../../utils/validadores';
import { Alert } from '../Alert/Alert';
import { Button } from '../Button/Button';
import { Input, Select, Textarea } from '../FormField/FormField';

const VAZIA = {
  nome: '', descricao: '', telefone: '', email: '', endereco: '', numero: '', complemento: '',
  bairro: '', cidade: '', estado: '', cep: '',
};

/** Converte a barbearia da API (endereço aninhado) para os campos do formulário. */
function paraFormulario(b) {
  if (!b) return VAZIA;
  return {
    nome: b.nome ?? '', descricao: b.descricao ?? '', telefone: b.telefone ?? '', email: b.email ?? '',
    endereco: b.endereco?.endereco ?? '', numero: b.endereco?.numero ?? '', complemento: b.endereco?.complemento ?? '',
    bairro: b.endereco?.bairro ?? '', cidade: b.endereco?.cidade ?? '', estado: b.endereco?.estado ?? '', cep: b.endereco?.cep ?? '',
  };
}

const max = (n) => (v) => tamanhoMaximo(v, n);
const regras = (v) => validar(v, {
  nome: [obrigatorio, max(120)],
  descricao: [max(1000)],
  telefone: [obrigatorio, telefone],
  email: [email, max(160)],
  endereco: [obrigatorio, max(160)],
  numero: [obrigatorio, max(10)],
  complemento: [max(80)],
  bairro: [obrigatorio, max(80)],
  cidade: [obrigatorio, max(80)],
  estado: [obrigatorio, uf],
  cep: [obrigatorio, cep],
});

/** Dados cadastrais da barbearia (proprietário e administração). */
export function BarbeariaForm({ barbearia, aoSalvar, aoCancelar, textoSalvar = 'Salvar' }) {
  const form = useForm(paraFormulario(barbearia), regras);
  const { valores: v, erros, handleChange } = form;
  const enviar = form.handleSubmit((valores) =>
    aoSalvar(Object.fromEntries(Object.entries(valores).map(([k, val]) => [k, val.trim() || null]))),
  );

  return (
    <form noValidate onSubmit={enviar} className="pilha">
      {form.erroGeral && <Alert tipo="erro">{form.erroGeral}</Alert>}
      <Input rotulo="Nome da barbearia" name="nome" value={v.nome} onChange={handleChange} erro={erros.nome} obrigatorio maxLength={120} />
      <Textarea rotulo="Descrição" name="descricao" value={v.descricao} onChange={handleChange} erro={erros.descricao} maxLength={1000} dica="Conte o estilo da casa, diferenciais e comodidades." />
      <div className="campos-2">
        <Input rotulo="Telefone" name="telefone" type="tel" inputMode="tel" value={v.telefone} onChange={handleChange} erro={erros.telefone} obrigatorio placeholder="(11) 3333-4444" />
        <Input rotulo="E-mail de contato" name="email" type="email" value={v.email} onChange={handleChange} erro={erros.email} />
      </div>
      <div className="campos-2">
        <Input rotulo="CEP" name="cep" inputMode="numeric" value={v.cep} onChange={handleChange} erro={erros.cep} obrigatorio placeholder="00000-000" maxLength={9} />
        <Input rotulo="Endereço" name="endereco" value={v.endereco} onChange={handleChange} erro={erros.endereco} obrigatorio placeholder="Rua, avenida…" />
        <Input rotulo="Número" name="numero" value={v.numero} onChange={handleChange} erro={erros.numero} obrigatorio maxLength={10} />
        <Input rotulo="Complemento" name="complemento" value={v.complemento} onChange={handleChange} erro={erros.complemento} maxLength={80} />
        <Input rotulo="Bairro" name="bairro" value={v.bairro} onChange={handleChange} erro={erros.bairro} obrigatorio maxLength={80} />
        <Input rotulo="Cidade" name="cidade" value={v.cidade} onChange={handleChange} erro={erros.cidade} obrigatorio maxLength={80} />
        <Select rotulo="Estado" name="estado" value={v.estado} onChange={handleChange} erro={erros.estado} obrigatorio vazio="Selecione" opcoes={UFS.map((s) => ({ valor: s, rotulo: s }))} />
      </div>
      <div className="acoes-formulario">
        {aoCancelar && <Button variante="secundario" onClick={aoCancelar}>Cancelar</Button>}
        <Button type="submit" carregando={form.enviando}>{textoSalvar}</Button>
      </div>
    </form>
  );
}
