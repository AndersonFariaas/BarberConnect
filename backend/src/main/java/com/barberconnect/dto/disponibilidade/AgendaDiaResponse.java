package com.barberconnect.dto.disponibilidade;

import com.barberconnect.model.StatusAgendamento;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Linha do tempo do dia do barbeiro (RF18): LIVRE, OCUPADO, BLOQUEADO e INTERVALO. */
public record AgendaDiaResponse(LocalDate data, Long barbeiroId, boolean fechado, boolean folga,
                                LocalTime abertura, LocalTime fechamento, List<Segmento> segmentos) {

    public enum TipoSegmento { LIVRE, OCUPADO, BLOQUEADO, INTERVALO }

    public record Segmento(LocalTime inicio, LocalTime fim, TipoSegmento tipo, Atendimento atendimento,
                           String motivo) {
    }

    /** Dados do cliente limitados a nome e telefone (LGPD). */
    public record Atendimento(Long agendamentoId, String clienteNome, String clienteTelefone, String servico,
                              StatusAgendamento status) {
    }
}
