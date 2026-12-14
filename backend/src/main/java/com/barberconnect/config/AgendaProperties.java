package com.barberconnect.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.ZoneId;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/** Parâmetros do motor de agenda (RN24, RN25, RN31, RN32). */
@Validated
@ConfigurationProperties(prefix = "app.agenda")
public record AgendaProperties(
        @DefaultValue("15") @Min(5) @Max(60) int passoMinutos,
        @DefaultValue("30") @Min(0) int antecedenciaMinimaMinutos,
        @DefaultValue("60") @Min(1) int horizonteDias,
        @DefaultValue("2") @Min(0) int prazoCancelamentoHoras,
        @DefaultValue("5") @Min(1) int maxFuturosPorCliente,
        @DefaultValue("America/Sao_Paulo") @NotNull ZoneId fuso) {
}
