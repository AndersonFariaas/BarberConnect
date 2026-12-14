package com.barberconnect.dto.usuario;

import com.barberconnect.validation.SenhaForte;
import jakarta.validation.constraints.NotBlank;

public record SenhaProvisoriaRequest(@NotBlank @SenhaForte String senhaProvisoria) {

    @Override
    public String toString() {
        return "SenhaProvisoriaRequest[***]";
    }
}
