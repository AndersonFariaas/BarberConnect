package com.barberconnect.dto.auth;

import com.barberconnect.model.Role;
import com.barberconnect.validation.SenhaForte;
import com.barberconnect.validation.Telefone;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Cadastro público (RF01, RF02, RN02–RN04). O perfil aceito é CLIENTE ou PROPRIETARIO. */
public record RegisterRequest(
        @NotBlank @Size(max = 120) String nome,
        @NotBlank @Email @Size(max = 160) String email,
        @NotBlank @Telefone String telefone,
        @NotBlank @SenhaForte String senha,
        @NotNull Role perfil,
        @AssertTrue(message = "é preciso declarar ter 18 anos ou mais") boolean maiorDeIdade,
        @AssertTrue(message = "é preciso aceitar os Termos de Uso e a Política de Privacidade") boolean aceiteTermos) {

    @Override
    public String toString() {
        return "RegisterRequest[perfil=" + perfil + "]"; // nunca registra senha ou dados pessoais em log
    }
}
