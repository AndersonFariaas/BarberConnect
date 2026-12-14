package com.barberconnect.dto.disponibilidade;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record HorariosLivresResponse(LocalDate data, Long barbeiroId, Long servicoId, Integer duracaoMinutos,
                                     BigDecimal preco, List<LocalTime> horarios) {
}
