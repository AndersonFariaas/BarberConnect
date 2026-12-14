package com.barberconnect.dto.auth;

import com.barberconnect.model.Role;
import java.util.List;

/** Usuário autenticado + perfis de barbeiro (RF04). */
public record MeResponse(Long id, String nome, String email, String telefone, Role role, boolean deveAlterarSenha,
                         boolean termosAceitos, List<PerfilBarbeiro> perfisBarbeiro) {

    public record PerfilBarbeiro(Long barbeiroId, Long barbeariaId, String barbeariaNome, boolean ativo) {
    }
}
