package com.barberconnect.dto.agendamento;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;

/** RN34: muda apenas data e horário (barbeiro e serviço são mantidos). */
public record ReagendamentoRequest(@NotNull LocalDate data, @NotNull LocalTime horarioInicio,
                                   @Size(max = 500) String observacao) {
}
