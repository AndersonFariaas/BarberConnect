package com.barberconnect.dto.auth;

import com.barberconnect.dto.usuario.UsuarioResponse;
import java.time.Instant;

public record AuthResponse(String token, String tipo, Instant expiraEm, UsuarioResponse usuario) {

    public AuthResponse(String token, Instant expiraEm, UsuarioResponse usuario) {
        this(token, "Bearer", expiraEm, usuario);
    }
}
