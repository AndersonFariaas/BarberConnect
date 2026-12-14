import { useState } from 'react';
import { useToast } from '../../hooks/useToast';
import { agendamentoService } from '../../services/agendamentoService';
import { CANCELADO_POR } from '../../utils/constantes';
import { dataCurta, dataHora, hora, moeda, telefone } from '../../utils/formatadores';
import { Button } from '../Button/Button';
import { ConfirmDialog } from '../ConfirmDialog/ConfirmDialog';
import { Modal } from '../Modal/Modal';
import { SeletorDeHorario } from '../SeletorDeHorario/SeletorDeHorario';
import { StatusBadge } from '../StatusBadge/StatusBadge';
import styles from './AgendamentoItem.module.css';

/**
 * Um agendamento com as ações que a API liberou para quem está vendo (campo `acoes`).
 * `perspectiva`: "cliente" mostra a barbearia; "profissional" e "admin" mostram o cliente.
 */
export function AgendamentoItem({ agendamento: a, perspectiva = 'cliente', aoAlterar }) {
  const toast = useToast();
  const [dialogo, setDialogo] = useState(null);
  const acoes = a.acoes ?? {};
  const ehCliente = perspectiva === 'cliente';

  async function cancelar(motivo) {
    await agendamentoService.cancelar(a.id, motivo);
    toast.sucesso('Agendamento cancelado.');
    setDialogo(null);
    aoAlterar?.();
  }

  async function mudarStatus(status) {
    await agendamentoService.atualizarStatus(a.id, status);
    toast.sucesso(status === 'COMPLETED' ? 'Atendimento concluído.' : 'Falta registrada.');
    setDialogo(null);
    aoAlterar?.();
  }

  const [dia, mes] = [a.data.slice(8, 10), a.data.slice(5, 7)];
  return (
    <article className={styles.item} aria-label={`Agendamento de ${dataCurta(a.data)} às ${hora(a.horarioInicio)}`}>
      <div className={styles.data} aria-hidden="true">
        <span className={styles.dia}>{dia}</span>
        <span className={styles.mes}>{mes}</span>
      </div>
      <div className={styles.detalhes}>
        <div className={styles.topo}>
          <p className={styles.horario}>
            <span className="sr-only">{dataCurta(a.data)}, </span>
            {hora(a.horarioInicio)}–{hora(a.horarioFim)}
          </p>
          <StatusBadge status={a.status} />
        </div>
        <p className={styles.servico}>{a.servico?.nome} <span className={styles.preco}>· {moeda(a.preco)}</span></p>
        <p className="texto-secundario">
          {ehCliente
            ? `${a.barbearia?.nome} · com ${a.barbeiro?.nome}`
            : `Cliente: ${a.cliente?.nome}${a.cliente?.telefone ? ` · ${telefone(a.cliente.telefone)}` : ''} · com ${a.barbeiro?.nome}`}
        </p>
        {ehCliente && a.barbearia?.endereco && (
          <p className="texto-secundario">{a.barbearia.endereco} — {a.barbearia.bairro}, {a.barbearia.cidade}</p>
        )}
        {a.observacao && <p className={styles.observacao}>“{a.observacao}”</p>}
        {a.cancelamento && (
          <p className={styles.cancelamento}>
            Cancelado {CANCELADO_POR[a.cancelamento.canceladoPor]} em {dataHora(a.cancelamento.data)}
            {a.cancelamento.motivo ? ` — ${a.cancelamento.motivo}` : ''}
          </p>
        )}
        {(acoes.podeCancelar || acoes.podeReagendar || acoes.podeAtualizarStatus) && (
          <div className={styles.acoes}>
            {acoes.podeAtualizarStatus && (
              <>
                <Button tamanho="sm" onClick={() => setDialogo('concluir')}>Concluir</Button>
                <Button tamanho="sm" variante="secundario" onClick={() => setDialogo('falta')}>Não compareceu</Button>
              </>
            )}
            {acoes.podeReagendar && (
              <Button tamanho="sm" variante="secundario" onClick={() => setDialogo('reagendar')}>Reagendar</Button>
            )}
            {acoes.podeCancelar && (
              <Button tamanho="sm" variante="fantasma" onClick={() => setDialogo('cancelar')}>Cancelar</Button>
            )}
          </div>
        )}
      </div>

      <ConfirmDialog
        aberto={dialogo === 'cancelar'}
        titulo="Cancelar agendamento"
        mensagem={`Cancelar ${a.servico?.nome} em ${dataCurta(a.data)} às ${hora(a.horarioInicio)}? O horário volta a ficar livre.`}
        textoConfirmar="Cancelar agendamento"
        pedirMotivo
        motivoObrigatorio={!ehCliente}
        rotuloMotivo={ehCliente ? 'Motivo (opcional)' : 'Motivo (o cliente verá esta mensagem)'}
        aoConfirmar={cancelar}
        aoCancelar={() => setDialogo(null)}
      />
      <ConfirmDialog
        aberto={dialogo === 'concluir'}
        titulo="Concluir atendimento"
        mensagem={`Confirmar que ${a.cliente?.nome} foi atendido(a)?`}
        textoConfirmar="Concluir"
        variante="primario"
        aoConfirmar={() => mudarStatus('COMPLETED')}
        aoCancelar={() => setDialogo(null)}
      />
      <ConfirmDialog
        aberto={dialogo === 'falta'}
        titulo="Registrar falta"
        mensagem={`Registrar que ${a.cliente?.nome} não compareceu? Essa ação não pode ser desfeita.`}
        textoConfirmar="Registrar falta"
        aoConfirmar={() => mudarStatus('NO_SHOW')}
        aoCancelar={() => setDialogo(null)}
      />
      {dialogo === 'reagendar' && (
        <ReagendarModal agendamento={a} aoFechar={() => setDialogo(null)} aoConcluir={() => { setDialogo(null); aoAlterar?.(); }} />
      )}
    </article>
  );
}

function ReagendarModal({ agendamento: a, aoFechar, aoConcluir }) {
  const toast = useToast();
  const [data, setData] = useState(null);
  const [horario, setHorario] = useState(null);
  const [erro, setErro] = useState(null);
  const [enviando, setEnviando] = useState(false);
  const [versao, setVersao] = useState(0);

  async function confirmar() {
    setEnviando(true);
    setErro(null);
    try {
      await agendamentoService.reagendar(a.id, data, horario);
      toast.sucesso(`Agendamento remarcado para ${dataCurta(data)} às ${horario}.`);
      aoConcluir();
    } catch (e) {
      setErro(e.mensagem);
      if (e.status === 409) {
        setHorario(null);
        setVersao((v) => v + 1);
      }
    } finally {
      setEnviando(false);
    }
  }

  return (
    <Modal
      aberto
      titulo="Reagendar"
      largura="lg"
      aoFechar={aoFechar}
      rodape={
        <>
          <Button variante="secundario" onClick={aoFechar}>Voltar</Button>
          <Button onClick={confirmar} disabled={!data || !horario} carregando={enviando}>Confirmar novo horário</Button>
        </>
      }
    >
      <p className="texto-secundario" style={{ marginBottom: 'var(--esp-4)' }}>
        {a.servico?.nome} com {a.barbeiro?.nome}. Atual: {dataCurta(a.data)} às {hora(a.horarioInicio)}.
      </p>
      {erro && <p role="alert" style={{ color: 'var(--cor-erro-texto)', marginBottom: 'var(--esp-4)' }}>{erro}</p>}
      <SeletorDeHorario
        barbeiroId={a.barbeiro.id}
        servicoId={a.servico.id}
        data={data}
        horario={horario}
        versao={versao}
        aoEscolherData={(d) => { setData(d); setHorario(null); }}
        aoEscolherHorario={setHorario}
      />
    </Modal>
  );
}
