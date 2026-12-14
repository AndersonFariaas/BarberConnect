package com.barberconnect.security;

import java.util.List;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

/** Autenticação já validada (JWT conferido e usuário ativo), com a autoridade ROLE_&lt;papel&gt;. */
public class UsuarioAutenticadoToken extends AbstractAuthenticationToken {

    private final UsuarioAutenticado usuario;

    public UsuarioAutenticadoToken(UsuarioAutenticado usuario) {
        super(List.of(new SimpleGrantedAuthority("ROLE_" + usuario.role().name())));
        this.usuario = usuario;
        setAuthenticated(true);
    }

    @Override
    public Object getCredentials() {
        return "";
    }

    @Override
    public UsuarioAutenticado getPrincipal() {
        return usuario;
    }

    @Override
    public String getName() {
        return String.valueOf(usuario.id());
    }
}
