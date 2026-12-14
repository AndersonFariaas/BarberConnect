package com.barberconnect.security;

import com.barberconnect.model.Role;
import com.barberconnect.model.Usuario;

/** Usuário da requisição, recarregado do banco a cada chamada (ativo e papel sempre atuais). */
public record UsuarioAutenticado(Long id, String nome, Role role, boolean deveAlterarSenha) {

    public static UsuarioAutenticado de(Usuario usuario) {
        return new UsuarioAutenticado(usuario.getId(), usuario.getNome(), usuario.getRole(), usuario.isDeveAlterarSenha());
    }

    public boolean is(Role papel) {
        return role == papel;
    }
}
