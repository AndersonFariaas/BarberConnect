package com.barberconnect.event;

/** Publicado quando o ADMIN suspende uma barbearia; os agendamentos futuros são cancelados (§3.6). */
public record BarbeariaSuspensaEvent(Long barbeariaId) {
}
