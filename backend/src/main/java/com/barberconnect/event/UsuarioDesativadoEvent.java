package com.barberconnect.event;

import com.barberconnect.model.Role;

/** Publicado quando o ADMIN desativa um usuário; os agendamentos futuros dele são cancelados (§3.6). */
public record UsuarioDesativadoEvent(Long usuarioId, Role role) {
}
