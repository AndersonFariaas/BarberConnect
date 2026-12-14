package com.barberconnect.dto.dashboard;

import com.barberconnect.dto.agendamento.AgendamentoResponse;
import java.util.List;

/** Painel do cliente: próximo agendamento, quantos futuros e os últimos atendimentos. */
public record DashboardClienteResponse(AgendamentoResponse proximoAgendamento, long agendamentosFuturos,
                                       int limiteAgendamentosFuturos, List<AgendamentoResponse> ultimosAtendimentos) {
}
