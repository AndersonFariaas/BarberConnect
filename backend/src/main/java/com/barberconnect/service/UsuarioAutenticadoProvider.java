package com.barberconnect.service;

import com.barberconnect.security.UsuarioAutenticado;
import java.util.Optional;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Acesso ao usuário da requisição (vazio em rotas públicas acessadas sem token). */
@Component
public class UsuarioAutenticadoProvider {

    public Optional<UsuarioAutenticado> atual() {
        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao != null && autenticacao.getPrincipal() instanceof UsuarioAutenticado usuario) {
            return Optional.of(usuario);
        }
        return Optional.empty();
    }

    public UsuarioAutenticado obrigatorio() {
        return atual().orElseThrow(() -> new AuthenticationCredentialsNotFoundException("Autenticação necessária"));
    }
}
