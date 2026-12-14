package com.barberconnect.dto.agendamento;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;

public record AgendamentoRequest(
        @NotNull Long barbeariaId,
        @NotNull Long barbeiroId,
        @NotNull Long servicoId,
        @NotNull LocalDate data,
        @NotNull LocalTime horarioInicio,
        @Size(max = 500) String observacao) {
}
