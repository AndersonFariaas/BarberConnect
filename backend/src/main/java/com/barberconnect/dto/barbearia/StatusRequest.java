package com.barberconnect.dto.barbearia;

import com.barberconnect.model.StatusBarbearia;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Mudança de status (RN09). O motivo é obrigatório para o ADMIN suspender. */
public record StatusRequest(@NotNull StatusBarbearia status, @Size(max = 255) String motivo) {
}
