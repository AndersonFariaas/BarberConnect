package com.barberconnect.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/** Parâmetros de segurança: custo do BCrypt, limitadores de tentativas e CORS. */
@Validated
@ConfigurationProperties(prefix = "app.seguranca")
public record SegurancaProperties(
        @DefaultValue("12") @Min(4) @Max(16) int bcryptCusto,
        @DefaultValue @Valid Limite login,
        @DefaultValue @Valid Limite cadastro,
        @DefaultValue("http://localhost:5173") List<String> corsOrigensPermitidas) {

    /** Até {@code maxTentativas} dentro de {@code janelaMinutos}; acima disso, 429. */
    public record Limite(
            @DefaultValue("5") @Min(1) int maxTentativas,
            @DefaultValue("15") @Min(1) int janelaMinutos) {
    }
}
