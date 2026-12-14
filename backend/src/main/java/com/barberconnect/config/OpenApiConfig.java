package com.barberconnect.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Documentação OpenAPI (Swagger UI habilitada apenas no perfil dev). */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI barberConnectOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("BarberConnect API")
                        .version("0.0.1")
                        .description("""
                                API de agendamento e gestão de barbearias.
                                Autentique-se em POST /api/auth/login e use o token no botão "Authorize".
                                Erros seguem a RFC 9457 (application/problem+json)."""))
                .components(new Components().addSecuritySchemes("bearer",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearer"));
    }
}
