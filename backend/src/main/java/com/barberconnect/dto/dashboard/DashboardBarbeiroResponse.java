package com.barberconnect.dto.dashboard;

import com.barberconnect.dto.agendamento.AgendamentoResponse;
import com.barberconnect.dto.disponibilidade.BloqueioResponse;
import java.time.LocalDate;
import java.util.List;

/** Painel do barbeiro: atendimentos do dia, próximos horários, concluídos no mês e bloqueios futuros. */
public record DashboardBarbeiroResponse(LocalDate data, List<AgendamentoResponse> atendimentosDoDia,
                                        List<AgendamentoResponse> proximosAtendimentos, long concluidosNoMes,
                                        List<BloqueioResponse> bloqueiosFuturos) {
}
