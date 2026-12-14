package com.barberconnect.validation;

import java.time.LocalTime;

/** Contrato dos DTOs validados por @HorarioCoerente. */
public interface Expediente {
    LocalTime horaAbertura();
    LocalTime horaFechamento();
    LocalTime intervaloInicio();
    LocalTime intervaloFim();
}
