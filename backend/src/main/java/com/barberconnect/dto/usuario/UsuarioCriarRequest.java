package com.barberconnect.dto.usuario;

import com.barberconnect.model.Role;
import com.barberconnect.validation.SenhaForte;
import com.barberconnect.validation.Telefone;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Criação pelo ADMIN (CLIENTE, PROPRIETARIO ou ADMIN), sempre com senha provisória (RN06). */
public record UsuarioCriarRequest(
        @NotBlank @Size(max = 120) String nome,
        @NotBlank @Email @Size(max = 160) String email,
        @Telefone String telefone,
        @NotNull Role role,
        @NotBlank @SenhaForte String senhaProvisoria) {

    @Override
    public String toString() {
        return "UsuarioCriarRequest[role=" + role + "]";
    }
}
