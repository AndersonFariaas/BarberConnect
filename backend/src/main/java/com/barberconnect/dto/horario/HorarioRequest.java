package com.barberconnect.dto.horario;

import com.barberconnect.validation.Expediente;
import com.barberconnect.validation.HorarioCoerente;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalTime;

/** RN19. Na edição, barbeariaId e diaSemana são ignorados (o dia da semana é imutável). */
@HorarioCoerente
public record HorarioRequest(
        Long barbeariaId,
        @Min(1) @Max(7) Integer diaSemana,
        @NotNull LocalTime horaAbertura,
        @NotNull LocalTime horaFechamento,
        LocalTime intervaloInicio,
        LocalTime intervaloFim,
        Boolean ativo) implements Expediente {
}
