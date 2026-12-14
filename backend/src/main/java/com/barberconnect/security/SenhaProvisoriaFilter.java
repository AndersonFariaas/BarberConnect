package com.barberconnect.security;

import com.barberconnect.exception.Problemas;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Com senha provisória pendente (RN06), só GET /api/auth/me e PATCH /api/auth/senha são aceitos;
 * o restante recebe 403 com codigo SENHA_PROVISORIA. Não é um bean: é registrado só na cadeia de segurança.
 */
public class SenhaProvisoriaFilter extends OncePerRequestFilter {

    private final Problemas problemas;

    public SenhaProvisoriaFilter(Problemas problemas) {
        this.problemas = problemas;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao != null && autenticacao.getPrincipal() instanceof UsuarioAutenticado usuario
                && usuario.deveAlterarSenha() && !permitido(request)) {
            problemas.escrever(response, HttpStatus.FORBIDDEN,
                    "Defina uma nova senha antes de continuar.", request.getRequestURI(),
                    Map.of("codigo", "SENHA_PROVISORIA"));
            return;
        }
        chain.doFilter(request, response);
    }

    private static boolean permitido(HttpServletRequest request) {
        String caminho = request.getRequestURI().substring(request.getContextPath().length());
        String metodo = request.getMethod();
        return ("GET".equals(metodo) && "/api/auth/me".equals(caminho))
                || ("PATCH".equals(metodo) && "/api/auth/senha".equals(caminho))
                || "OPTIONS".equals(metodo);
    }
}
