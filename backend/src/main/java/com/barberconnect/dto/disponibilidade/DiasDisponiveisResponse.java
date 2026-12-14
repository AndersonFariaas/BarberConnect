package com.barberconnect.dto.disponibilidade;

import java.time.LocalDate;
import java.util.List;

public record DiasDisponiveisResponse(String mes, Long barbeiroId, Long servicoId, List<LocalDate> dias) {
}
