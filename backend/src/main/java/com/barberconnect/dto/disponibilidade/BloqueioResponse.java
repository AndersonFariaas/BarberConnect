package com.barberconnect.dto.disponibilidade;

import com.barberconnect.model.TipoDisponibilidade;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

public record BloqueioResponse(Long id, Long barbeiroId, LocalDate data, TipoDisponibilidade tipo,
                               LocalTime horaInicio, LocalTime horaFim, String motivo, String criadoPor,
                               Instant dataCriacao) {
}
