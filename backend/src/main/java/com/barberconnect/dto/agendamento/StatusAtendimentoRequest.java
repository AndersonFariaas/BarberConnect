package com.barberconnect.dto.agendamento;

import com.barberconnect.model.StatusAgendamento;
import jakarta.validation.constraints.NotNull;

/** COMPLETED ou NO_SHOW (RF17). */
public record StatusAtendimentoRequest(@NotNull StatusAgendamento status) {
}
