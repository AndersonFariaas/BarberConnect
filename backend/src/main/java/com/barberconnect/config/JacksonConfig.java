package com.barberconnect.config;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalTimeSerializer;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Convenções da API (arquitetura.md §5): horas em "HH:mm" e carimbos ISO-8601 com o
 * deslocamento de São Paulo (ex.: 2026-12-13T20:00:00-03:00).
 */
@Configuration
public class JacksonConfig {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter HORA_ENTRADA = DateTimeFormatter.ofPattern("HH:mm[:ss]");

    @Bean
    public Jackson2ObjectMapperBuilderCustomizer convencoesDaApi(AgendaProperties agenda) {
        SimpleModule modulo = new SimpleModule("barberconnect");
        modulo.addSerializer(LocalTime.class, new LocalTimeSerializer(HORA));
        modulo.addDeserializer(LocalTime.class, new LocalTimeDeserializer(HORA_ENTRADA));
        modulo.addSerializer(Instant.class, new JsonSerializer<>() {
            @Override
            public void serialize(Instant valor, JsonGenerator gerador, SerializerProvider provider) throws IOException {
                gerador.writeString(DateTimeFormatter.ISO_OFFSET_DATE_TIME
                        .format(valor.atZone(agenda.fuso()).toOffsetDateTime().withNano(0)));
            }
        });
        return builder -> builder.modulesToInstall(modulo);
    }
}
