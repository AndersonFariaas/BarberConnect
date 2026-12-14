package com.barberconnect.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.util.Base64;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * Configuração do JWT (ADR-02). Sem JWT_SECRET válido a aplicação não sobe (falha rápida).
 */
@Validated
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        @NotBlank(message = "defina JWT_SECRET (Base64, pelo menos 32 bytes)") String secret,
        @DefaultValue("240") @Min(1) int expiracaoMinutos,
        @DefaultValue("barberconnect") @NotBlank String emissor) {

    public static final int TAMANHO_MINIMO_BYTES = 32;

    public JwtProperties {
        if (secret != null && !secret.isBlank()) {
            byte[] chave;
            try {
                chave = Base64.getDecoder().decode(secret.trim());
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("JWT_SECRET deve estar em Base64 (gere com: openssl rand -base64 48)", e);
            }
            if (chave.length < TAMANHO_MINIMO_BYTES) {
                throw new IllegalArgumentException("JWT_SECRET deve ter pelo menos 256 bits (32 bytes)");
            }
        }
    }

    public byte[] chave() {
        return Base64.getDecoder().decode(secret.trim());
    }
}
