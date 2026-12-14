import { useState } from 'react';
import { useApi } from '../../hooks/useApi';
import { useForm } from '../../hooks/useForm';
import { useToast } from '../../hooks/useToast';
import { disponibilidadeService } from '../../services/disponibilidadeService';
import { data as formatarData, dataCurta, hora, hoje } from '../../utils/formatadores';
import { obrigatorio, tamanhoMaximo, validar } from '../../utils/validadores';
import { Alert } from '../Alert/Alert';
import { Button } from '../Button/Button';
import { Card } from '../Card/Card';
import { ConfirmDialog } from '../ConfirmDialog/ConfirmDialog';
import { EmptyState } from '../EmptyState/EmptyState';
import { ErrorMessage } from '../ErrorMessage/ErrorMessage';
import { Input, Select } from '../FormField/FormField';
import { Loading } from '../Loading/Loading';
import { Table } from '../Table/Table';

const INICIAIS = { tipo: 'BLOQUEIO', data: '', dataFim: '', horaInicio: '', horaFim: '', motivo: '' };

function regras(v) {
  const erros = validar(v, {
    data: [obrigatorio],
    motivo: [(m) => tamanhoMaximo(m, 255)],
    ...(v.tipo === 'BLOQUEIO' ? { horaInicio: [obrigatorio], horaFim: [obrigatorio] } : {}),
  });
  if (v.tipo === 'BLOQUEIO' && v.horaInicio && v.horaFim && v.horaFim <= v.horaInicio) {
    erros.horaFim = 'O fim precisa ser depois do início.';
  }
  if (v.tipo === 'FOLGA' && v.dataFim && v.data && v.dataFim < v.data) {
    erros.dataFim = 'A data final precisa ser igual ou posterior à inicial.';
  }
  return erros;
}

/** Bloqueios de horário e folgas de um barbeiro (RF19). Usado pelo barbeiro e pelo proprietário. */
export function GerenciarBloqueios({ barbeiroId }) {
  const toast = useToast();
  const lista = useApi(() => disponibilidadeService.listarBloqueios(barbeiroId), ['bloqueios', barbeiroId]);
  const [conflitos, setConflitos] = useState(null);
  const [removendo, setRemovendo] = useState(null);
  const form = useForm(INICIAIS, regras);
  const { valores: v, erros, handleChange } = form;

  const salvar = form.handleSubmit(async (valores) => {
    setConflitos(null);
    const folga = valores.tipo === 'FOLGA';
    try {
      const criados = await disponibilidadeService.criarBloqueios({
        barbeiroId,
        tipo: valores.tipo,
        data: valores.data,
        dataFim: folga && valores.dataFim ? valores.dataFim : undefined,
        horaInicio: folga ? undefined : valores.horaInicio,
        horaFim: folga ? undefined : valores.horaFim,
        motivo: valores.motivo.trim() || undefined,
      });
      toast.sucesso(criados.length > 1 ? `${criados.length} dias de folga cadastrados.` : 'Cadastrado com sucesso.');
      form.reiniciar({ ...INICIAIS, tipo: valores.tipo });
      lista.recarregar();
    } catch (erro) {
      if (erro.dados?.conflitos) setConflitos(erro.dados.conflitos);
      throw erro;
    }
  });

  async function remover() {
    await disponibilidadeService.removerBloqueio(removendo.id);
    toast.sucesso('Removido. O horário voltou a ficar disponível.');
    setRemovendo(null);
    lista.recarregar();
  }

  return (
    <div className="pilha">
      <Card titulo="Novo bloqueio ou folga">
        <form noValidate onSubmit={salvar} className="pilha">
          {/* Com a lista de conflitos, ela substitui a mensagem genérica do 409 (que dizia o mesmo em menos detalhe). */}
          {form.erroGeral && !conflitos && <Alert tipo="erro">{form.erroGeral}</Alert>}
          {conflitos && (
            <Alert tipo="erro" titulo="Há atendimentos marcados neste período">
              <ul>
                {conflitos.map((c) => (
                  <li key={c.agendamentoId}>{dataCurta(c.data)} · {hora(c.horarioInicio)}–{hora(c.horarioFim)} · {c.cliente}</li>
                ))}
              </ul>
              Cancele ou remarque esses atendimentos antes de bloquear o período.
            </Alert>
          )}
          <div className="campos-2">
            <Select
              rotulo="Tipo"
              name="tipo"
              value={v.tipo}
              onChange={handleChange}
              opcoes={[{ valor: 'BLOQUEIO', rotulo: 'Bloqueio de horário' }, { valor: 'FOLGA', rotulo: 'Folga (dia inteiro)' }]}
            />
            <Input rotulo={v.tipo === 'FOLGA' ? 'Primeiro dia' : 'Data'} type="date" name="data" min={hoje()} value={v.data} onChange={handleChange} erro={erros.data} obrigatorio />
            {v.tipo === 'FOLGA' ? (
              <Input rotulo="Último dia" type="date" name="dataFim" min={v.data || hoje()} value={v.dataFim} onChange={handleChange} erro={erros.dataFim} dica="Opcional, para folgas de vários dias (até 31)." />
            ) : (
              <>
                <Input rotulo="Início" type="time" step="900" name="horaInicio" value={v.horaInicio} onChange={handleChange} erro={erros.horaInicio} obrigatorio />
                <Input rotulo="Fim" type="time" step="900" name="horaFim" value={v.horaFim} onChange={handleChange} erro={erros.horaFim} obrigatorio />
              </>
            )}
            <Input rotulo="Motivo" name="motivo" value={v.motivo} onChange={handleChange} erro={erros.motivo} maxLength={255} dica="Opcional. Só a equipe vê." />
          </div>
          <div className="acoes-formulario">
            <Button type="submit" carregando={form.enviando}>Cadastrar</Button>
          </div>
        </form>
      </Card>

      <Card titulo="Próximos bloqueios e folgas">
        {lista.carregando && !lista.dados && <Loading />}
        {lista.erro && <ErrorMessage erro={lista.erro} aoTentarNovamente={lista.recarregar} />}
        {lista.dados && lista.dados.length === 0 && (
          <EmptyState titulo="Nenhum bloqueio cadastrado" descricao="A agenda segue o horário de funcionamento da barbearia." />
        )}
        {lista.dados && lista.dados.length > 0 && (
          <Table
            legenda="Bloqueios e folgas"
            linhas={lista.dados}
            colunas={[
              { chave: 'data', titulo: 'Data', render: (b) => formatarData(b.data) },
              { chave: 'tipo', titulo: 'Tipo', render: (b) => (b.tipo === 'FOLGA' ? 'Folga' : 'Bloqueio') },
              { chave: 'horario', titulo: 'Horário', render: (b) => (b.tipo === 'FOLGA' ? 'Dia inteiro' : `${hora(b.horaInicio)}–${hora(b.horaFim)}`) },
              { chave: 'motivo', titulo: 'Motivo', render: (b) => b.motivo || '—' },
              { chave: 'criadoPor', titulo: 'Cadastrado por' },
              {
                chave: 'acoes', titulo: 'Ações', alinhar: 'direita',
                render: (b) => <Button tamanho="sm" variante="fantasma" onClick={() => setRemovendo(b)}>Remover</Button>,
              },
            ]}
          />
        )}
      </Card>

      <ConfirmDialog
        aberto={Boolean(removendo)}
        titulo="Remover"
        mensagem={removendo ? `Remover ${removendo.tipo === 'FOLGA' ? 'a folga' : 'o bloqueio'} de ${formatarData(removendo.data)}?` : ''}
        textoConfirmar="Remover"
        aoConfirmar={remover}
        aoCancelar={() => setRemovendo(null)}
      />
    </div>
  );
}
