package com.barberconnect.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/** Diretório das imagens enviadas (fora do código-fonte) e tamanho máximo. */
@Validated
@ConfigurationProperties(prefix = "app.upload")
public record UploadProperties(
        @DefaultValue("./uploads") @NotBlank String diretorio,
        @DefaultValue("2097152") long tamanhoMaximoBytes) {
}
