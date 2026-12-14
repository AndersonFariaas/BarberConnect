package com.barberconnect.security;

import com.barberconnect.exception.AcessoNegadoException;
import com.barberconnect.exception.Problemas;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

/** 403 em JSON (RFC 9457): autenticado, mas sem permissão (papel ou propriedade). */
@Component
public class JsonAccessDeniedHandler implements AccessDeniedHandler {

    private final Problemas problemas;

    public JsonAccessDeniedHandler(Problemas problemas) {
        this.problemas = problemas;
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException ex)
            throws IOException {
        String detalhe = ex instanceof AcessoNegadoException
                ? ex.getMessage()
                : "Você não tem permissão para realizar esta operação.";
        problemas.escrever(response, HttpStatus.FORBIDDEN, detalhe, request.getRequestURI(), Map.of());
    }
}
