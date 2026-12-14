package com.barberconnect.dto.auth;

import com.barberconnect.validation.SenhaForte;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * {@code aceiteTermos} só é exigido de quem ainda não tem o aceite registrado: as contas criadas pelo proprietário ou
 * pelo administrador (senha provisória) aceitam os Termos e a Política de Privacidade no primeiro acesso.
 */
public record AlterarSenhaRequest(@NotBlank @Size(max = 200) String senhaAtual, @NotBlank @SenhaForte String novaSenha,
                                  Boolean aceiteTermos) {

    @Override
    public String toString() {
        return "AlterarSenhaRequest[***]";
    }
}
