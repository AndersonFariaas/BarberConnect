import { useState } from 'react';
import { useApi } from '../../hooks/useApi';
import { disponibilidadeService } from '../../services/disponibilidadeService';
import { LIMITE_HORIZONTE_DIAS } from '../../utils/constantes';
import { dataPorExtenso, hoje, mesDe, somarDias, somarMeses } from '../../utils/formatadores';
import { Calendar } from '../Calendar/Calendar';
import { EmptyState } from '../EmptyState/EmptyState';
import { ErrorMessage } from '../ErrorMessage/ErrorMessage';
import { Loading } from '../Loading/Loading';
import { TimeSlotPicker } from '../TimeSlotPicker/TimeSlotPicker';
import styles from './SeletorDeHorario.module.css';

/**
 * Escolha de data (só dias com vaga) e horário livre para um barbeiro e serviço.
 * Mudar `versao` força nova consulta (ex.: depois de um 409 "horário ocupado").
 */
export function SeletorDeHorario({ barbeiroId, servicoId, data, horario, aoEscolherData, aoEscolherHorario, versao = 0 }) {
  const primeiroMes = mesDe(hoje());
  const ultimoMes = mesDe(somarDias(hoje(), LIMITE_HORIZONTE_DIAS));
  const [mes, setMes] = useState(data ? mesDe(data) : primeiroMes);

  const dias = useApi(
    () => disponibilidadeService.diasDisponiveis(barbeiroId, servicoId, mes),
    ['dias', barbeiroId, servicoId, mes, versao],
  );
  const horarios = useApi(
    () => disponibilidadeService.horariosLivres(barbeiroId, servicoId, data),
    ['horarios', barbeiroId, servicoId, data, versao],
    { ativo: Boolean(data) },
  );

  return (
    <div className={styles.seletor}>
      <div>
        <h3 className={styles.subtitulo}>Escolha o dia</h3>
        {dias.erro ? (
          <ErrorMessage erro={dias.erro} aoTentarNovamente={dias.recarregar} />
        ) : (
          <Calendar
            mes={mes}
            disponiveis={dias.dados?.dias ?? []}
            selecionado={data}
            carregando={dias.carregando}
            aoSelecionar={aoEscolherData}
            aoMudarMes={(delta) => setMes((m) => somarMeses(m, delta))}
            podeVoltar={mes > primeiroMes}
            podeAvancar={mes < ultimoMes}
          />
        )}
        {!dias.carregando && dias.dados && dias.dados.dias.length === 0 && (
          <p className="texto-secundario">Nenhum dia com vaga neste mês. Experimente o próximo.</p>
        )}
      </div>
      <div>
        <h3 className={styles.subtitulo}>{data ? `Horários de ${dataPorExtenso(data)}` : 'Escolha o horário'}</h3>
        {!data && <p className="texto-secundario">Selecione um dia no calendário para ver os horários livres.</p>}
        {data && horarios.carregando && <Loading texto="Buscando horários livres…" compacto />}
        {data && horarios.erro && <ErrorMessage erro={horarios.erro} aoTentarNovamente={horarios.recarregar} />}
        {data && horarios.dados && !horarios.carregando && (
          horarios.dados.horarios.length ? (
            <TimeSlotPicker horarios={horarios.dados.horarios} selecionado={horario} aoSelecionar={aoEscolherHorario} />
          ) : (
            <EmptyState titulo="Sem horários livres neste dia" descricao="Escolha outra data no calendário." />
          )
        )}
      </div>
    </div>
  );
}
