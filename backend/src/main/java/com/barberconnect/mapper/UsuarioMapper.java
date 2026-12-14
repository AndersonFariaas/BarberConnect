package com.barberconnect.mapper;

import com.barberconnect.dto.usuario.UsuarioResponse;
import com.barberconnect.model.Usuario;

public final class UsuarioMapper {

    private UsuarioMapper() {
    }

    public static UsuarioResponse toResponse(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getNome(), u.getEmail(), u.getTelefone(), u.getRole(), u.isAtivo(),
                u.isDeveAlterarSenha(), u.getDataCriacao());
    }
}
