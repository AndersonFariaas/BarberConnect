package com.barberconnect.dto.barbeiro;

import com.barberconnect.validation.SenhaForte;
import com.barberconnect.validation.Telefone;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Cadastro de barbeiro pelo proprietário (RF23): cria um usuário BARBEIRO com senha provisória
 * ou, com vincularProprietario = true, vincula o próprio proprietário ("eu também atendo").
 */
public record BarbeiroCriarRequest(
        @NotNull Long barbeariaId,
        boolean vincularProprietario,
        @Size(max = 120) String nome,
        @Email @Size(max = 160) String email,
        @Telefone String telefone,
        @SenhaForte String senhaProvisoria,
        @Size(max = 500) String descricao,
        @Size(max = 100) String especialidade,
        List<@NotNull Long> servicoIds) {

    @Override
    public String toString() {
        return "BarbeiroCriarRequest[barbeariaId=" + barbeariaId + "]";
    }
}
