package com.barberconnect.security;

import com.barberconnect.model.Usuario;
import com.barberconnect.repository.UsuarioRepository;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Converte o JWT já validado (assinatura, exp e iss) num usuário autenticado, carregando-o do banco
 * pela PK: conta desativada ou removida deixa de valer na requisição seguinte (RN05), e tokens emitidos antes
 * da última troca de senha também (ADR-23).
 */
@Component
public class UsuarioJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UsuarioRepository usuarios;

    public UsuarioJwtAuthenticationConverter(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    @Override
    @Transactional(readOnly = true)
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Long id;
        try {
            id = Long.valueOf(jwt.getSubject());
        } catch (NumberFormatException e) {
            throw new InvalidBearerTokenException("Token inválido");
        }
        Usuario usuario = usuarios.findById(id)
                .filter(Usuario::isAtivo)
                .orElseThrow(() -> new InvalidBearerTokenException("Usuário inexistente ou inativo"));
        if (!usuario.aceitaTokenEmitidoEm(jwt.getIssuedAt())) {
            throw new InvalidBearerTokenException("Token emitido antes da última troca de senha");
        }
        return new UsuarioAutenticadoToken(UsuarioAutenticado.de(usuario));
    }
}
