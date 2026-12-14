package com.barberconnect.dto.usuario;

import com.barberconnect.model.Role;
import java.time.Instant;

public record UsuarioResponse(Long id, String nome, String email, String telefone, Role role, boolean ativo,
                              boolean deveAlterarSenha, Instant dataCriacao) {
}
