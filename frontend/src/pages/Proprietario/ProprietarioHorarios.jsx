import { useState } from 'react';
import { Alert } from '../../components/Alert/Alert';
import { Button } from '../../components/Button/Button';
import { Card } from '../../components/Card/Card';
import { ErrorMessage } from '../../components/ErrorMessage/ErrorMessage';
import { Checkbox, Input } from '../../components/FormField/FormField';
import { Loading } from '../../components/Loading/Loading';
import { useApi } from '../../hooks/useApi';
import { useToast } from '../../hooks/useToast';
import { horarioService } from '../../services/horarioService';
import { DIAS_SEMANA } from '../../utils/constantes';
import { hora } from '../../utils/formatadores';
import { AreaProprietario } from './AreaProprietario';
import styles from './Proprietario.module.css';

/** Horário de funcionamento por dia da semana, com intervalo opcional (RF23). */
export function ProprietarioHorarios() {
  return (
    <AreaProprietario titulo="Horário de funcionamento" descricao="Os horários livres são calculados a partir destes dados.">
      {(atual) => <Conteudo barbeariaId={atual.id} />}
    </AreaProprietario>
  );
}

function Conteudo({ barbeariaId }) {
  const lista = useApi(() => horarioService.listar(barbeariaId), ['horarios', barbeariaId]);
  if (lista.carregando && !lista.dados) return <Loading />;
  if (lista.erro) return <ErrorMessage erro={lista.erro} aoTentarNovamente={lista.recarregar} />;
  if (!lista.dados) return null;
  return (
    <Card titulo="Semana">
      <p className="texto-secundario">Salve cada dia separadamente. Alterações que deixem atendimentos marcados fora do expediente são recusadas.</p>
      {Object.keys(DIAS_SEMANA).map((dia) => (
        <Dia
          key={`${barbeariaId}-${dia}`}
          barbeariaId={barbeariaId}
          diaSemana={Number(dia)}
          horario={lista.dados.find((h) => h.diaSemana === Number(dia))}
          aoSalvar={lista.recarregar}
        />
      ))}
    </Card>
  );
}

function valoresDe(h) {
  return {
    ativo: h ? h.ativo : false,
    horaAbertura: h ? hora(h.horaAbertura) : '09:00',
    horaFechamento: h ? hora(h.horaFechamento) : '19:00',
    intervaloInicio: h?.intervaloInicio ? hora(h.intervaloInicio) : '',
    intervaloFim: h?.intervaloFim ? hora(h.intervaloFim) : '',
  };
}

function validarDia(v) {
  if (!v.ativo) return null;
  if (!v.horaAbertura || !v.horaFechamento) return 'Informe abertura e fechamento.';
  if (v.horaFechamento <= v.horaAbertura) return 'O fechamento precisa ser depois da abertura.';
  if (Boolean(v.intervaloInicio) !== Boolean(v.intervaloFim)) return 'Informe início e fim do intervalo, ou deixe os dois vazios.';
  if (v.intervaloInicio && (v.intervaloInicio <= v.horaAbertura || v.intervaloFim >= v.horaFechamento || v.intervaloFim <= v.intervaloInicio)) {
    return 'O intervalo precisa ficar dentro do expediente.';
  }
  return null;
}

function Dia({ barbeariaId, diaSemana, horario, aoSalvar }) {
  const toast = useToast();
  const [v, setV] = useState(() => valoresDe(horario));
  const [erro, setErro] = useState(null);
  const [enviando, setEnviando] = useState(false);
  const original = valoresDe(horario);
  const alterado = JSON.stringify(v) !== JSON.stringify(original);
  const mudar = (campo) => (e) => setV((atual) => ({ ...atual, [campo]: e.target.type === 'checkbox' ? e.target.checked : e.target.value }));

  async function salvar() {
    const problema = validarDia(v);
    setErro(problema);
    if (problema) return;
    setEnviando(true);
    const dados = {
      barbeariaId, diaSemana, ativo: v.ativo,
      horaAbertura: v.horaAbertura, horaFechamento: v.horaFechamento,
      intervaloInicio: v.intervaloInicio || null, intervaloFim: v.intervaloFim || null,
    };
    try {
      if (horario) await horarioService.atualizar(horario.id, dados);
      else await horarioService.criar(dados);
      toast.sucesso(`${DIAS_SEMANA[diaSemana]} atualizado.`);
      aoSalvar();
    } catch (e) {
      setErro(e.mensagem);
    } finally {
      setEnviando(false);
    }
  }

  return (
    <div className={styles.dia} role="group" aria-label={DIAS_SEMANA[diaSemana]}>
      <span className={styles.diaNome}>{DIAS_SEMANA[diaSemana]}</span>
      <Checkbox rotulo="Aberto" checked={v.ativo} onChange={mudar('ativo')} className={styles.diaAberto} />
      <Input rotulo="Abre" type="time" step="900" value={v.horaAbertura} onChange={mudar('horaAbertura')} disabled={!v.ativo} />
      <Input rotulo="Fecha" type="time" step="900" value={v.horaFechamento} onChange={mudar('horaFechamento')} disabled={!v.ativo} />
      <Input rotulo="Pausa de" type="time" step="900" value={v.intervaloInicio} onChange={mudar('intervaloInicio')} disabled={!v.ativo} />
      <Input rotulo="Pausa até" type="time" step="900" value={v.intervaloFim} onChange={mudar('intervaloFim')} disabled={!v.ativo} />
      <div className={styles.diaSalvar}>
        <Button tamanho="sm" bloco variante={alterado ? 'primario' : 'secundario'} disabled={!alterado} carregando={enviando} onClick={salvar}>
          Salvar
        </Button>
      </div>
      {erro && <div className={styles.diaErro}><Alert tipo="erro">{erro}</Alert></div>}
    </div>
  );
}
