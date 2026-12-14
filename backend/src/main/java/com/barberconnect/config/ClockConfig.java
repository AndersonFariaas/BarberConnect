package com.barberconnect.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * "Agora" vem sempre deste relógio, no fuso de São Paulo (RN36, RN38).
 * Os testes substituem o bean por um relógio fixo.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock(AgendaProperties agenda) {
        return Clock.system(agenda.fuso());
    }
}
