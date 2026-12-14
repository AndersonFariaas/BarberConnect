package com.barberconnect.dto.disponibilidade;

import com.barberconnect.model.TipoDisponibilidade;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;

/** BLOQUEIO (com horas) ou FOLGA (dia inteiro); dataFim opcional gera um registro por dia (RN22). */
public record BloqueioRequest(
        @NotNull Long barbeiroId,
        @NotNull TipoDisponibilidade tipo,
        @NotNull LocalDate data,
        LocalDate dataFim,
        LocalTime horaInicio,
        LocalTime horaFim,
        @Size(max = 255) String motivo) {
}
