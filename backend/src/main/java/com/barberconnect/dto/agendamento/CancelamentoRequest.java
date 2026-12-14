package com.barberconnect.dto.agendamento;

import jakarta.validation.constraints.Size;

/** O motivo é obrigatório para todos, exceto o cliente (RN32). */
public record CancelamentoRequest(@Size(max = 255) String motivo) {
}
