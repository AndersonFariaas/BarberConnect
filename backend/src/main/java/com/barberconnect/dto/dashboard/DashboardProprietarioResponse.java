package com.barberconnect.dto.dashboard;

/** Painel do proprietário para uma barbearia (contagens reais; mês = mês corrente). */
public record DashboardProprietarioResponse(Long barbeariaId, String barbeariaNome, long barbeirosAtivos,
                                            long servicosAtivos, long agendamentosHoje, long agendamentosFuturos,
                                            long concluidosNoMes, long canceladosNoMes, long faltasNoMes) {
}
