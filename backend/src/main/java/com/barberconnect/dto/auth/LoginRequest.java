package com.barberconnect.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(@NotBlank @Size(max = 160) String email, @NotBlank @Size(max = 200) String senha) {

    @Override
    public String toString() {
        return "LoginRequest[***]";
    }
}
