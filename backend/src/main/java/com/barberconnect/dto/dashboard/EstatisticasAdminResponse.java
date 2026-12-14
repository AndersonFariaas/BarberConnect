package com.barberconnect.dto.dashboard;

import com.barberconnect.model.Role;
import com.barberconnect.model.StatusAgendamento;
import com.barberconnect.model.StatusBarbearia;
import java.util.List;
import java.util.Map;

/** Estatísticas gerais para o ADMIN (todas calculadas no banco). */
public record EstatisticasAdminResponse(List<UsuariosPorPerfil> usuarios, Map<StatusBarbearia, Long> barbearias,
                                        Map<StatusAgendamento, Long> agendamentosNoMes,
                                        Map<StatusAgendamento, Long> agendamentosTotal) {

    public record UsuariosPorPerfil(Role role, long ativos, long inativos) {
    }
}
