package com.barberconnect.dto.usuario;

import com.barberconnect.validation.Telefone;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Edição pelo ADMIN. O papel é imutável (requisitos.md §2.1). */
public record UsuarioAtualizarRequest(
        @NotBlank @Size(max = 120) String nome,
        @NotBlank @Email @Size(max = 160) String email,
        @Telefone String telefone,
        @NotNull Boolean ativo) {
}
