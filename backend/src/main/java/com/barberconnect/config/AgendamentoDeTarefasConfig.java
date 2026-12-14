package com.barberconnect.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Liga as tarefas periódicas (hoje, só a limpeza do limitador de tentativas de login). */
@Configuration
@EnableScheduling
public class AgendamentoDeTarefasConfig {
}
