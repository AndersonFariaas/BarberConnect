package com.barberconnect.dto.horario;

import java.time.LocalTime;

public record HorarioResponse(Long id, Long barbeariaId, Integer diaSemana, LocalTime horaAbertura,
                              LocalTime horaFechamento, LocalTime intervaloInicio, LocalTime intervaloFim,
                              boolean ativo) {
}
