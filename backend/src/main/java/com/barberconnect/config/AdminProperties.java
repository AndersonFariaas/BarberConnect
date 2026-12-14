package com.barberconnect.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Credenciais do primeiro ADMIN (ADMIN_EMAIL / ADMIN_PASSWORD), usadas só se não houver nenhum. */
@ConfigurationProperties(prefix = "app.admin")
public record AdminProperties(String email, String senha) {

    public boolean configurado() {
        return email != null && !email.isBlank() && senha != null && !senha.isBlank();
    }
}
