package com.barberconnect.dto.usuario;

import com.barberconnect.validation.Telefone;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Edição do próprio perfil (RF05): somente nome e telefone. */
public record PerfilRequest(@NotBlank @Size(max = 120) String nome, @Telefone String telefone) {
}
