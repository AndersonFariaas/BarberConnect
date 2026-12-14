package com.barberconnect.service;

import com.barberconnect.exception.AcessoNegadoException;
import com.barberconnect.model.Barbearia;
import com.barberconnect.model.Barbeiro;
import com.barberconnect.model.Role;
import com.barberconnect.security.UsuarioAutenticado;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * Terceira camada de autorização (arquitetura.md §7.3): confere o VÍNCULO entre o usuário
 * autenticado e o recurso, nunca confiando em IDs vindos do cliente (anti-IDOR).
 */
@Service
public class AutorizacaoService {

    private final UsuarioAutenticadoProvider provider;

    public AutorizacaoService(UsuarioAutenticadoProvider provider) {
        this.provider = provider;
    }

    public UsuarioAutenticado usuario() {
        return provider.obrigatorio();
    }

    public Optional<UsuarioAutenticado> usuarioOpcional() {
        return provider.atual();
    }

    public boolean ehAdmin() {
        return provider.atual().map(u -> u.is(Role.ADMIN)).orElse(false);
    }

    public boolean ehDono(Barbearia barbearia) {
        return provider.atual().map(u -> barbearia.pertenceA(u.id())).orElse(false);
    }

    public boolean ehProprioBarbeiro(Barbeiro barbeiro) {
        return provider.atual().map(u -> barbeiro.getUsuario().getId().equals(u.id())).orElse(false);
    }

    public void garantirDono(Barbearia barbearia) {
        if (!ehDono(barbearia)) {
            throw new AcessoNegadoException("Apenas o proprietário desta barbearia pode realizar esta operação.");
        }
    }

    public void garantirDonoOuAdmin(Barbearia barbearia) {
        if (!ehDono(barbearia) && !ehAdmin()) {
            throw new AcessoNegadoException("Apenas o proprietário desta barbearia pode realizar esta operação.");
        }
    }

    /** Agenda do barbeiro (bloqueios, linha do tempo): o próprio barbeiro ou o dono da barbearia (RN23). */
    public void garantirGestaoDaAgenda(Barbeiro barbeiro) {
        if (!ehProprioBarbeiro(barbeiro) && !ehDono(barbeiro.getBarbearia())) {
            throw new AcessoNegadoException("Você só pode gerenciar a sua própria agenda.");
        }
    }
}
