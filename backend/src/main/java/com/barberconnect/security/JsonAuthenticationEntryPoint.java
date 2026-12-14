package com.barberconnect.security;

import com.barberconnect.exception.Problemas;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

/** 401 em JSON (RFC 9457): sem token, token inválido/expirado ou usuário inativo. */
@Component
public class JsonAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final Problemas problemas;

    public JsonAuthenticationEntryPoint(Problemas problemas) {
        this.problemas = problemas;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException ex)
            throws IOException {
        response.setHeader("WWW-Authenticate", "Bearer");
        problemas.escrever(response, HttpStatus.UNAUTHORIZED,
                "Autenticação necessária. Faça login novamente.", request.getRequestURI(), Map.of());
    }
}
