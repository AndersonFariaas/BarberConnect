package com.barberconnect.dto.barbearia;

import com.barberconnect.validation.Cep;
import com.barberconnect.validation.Telefone;
import com.barberconnect.validation.Uf;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BarbeariaRequest(
        @NotBlank @Size(max = 120) String nome,
        @Size(max = 1000) String descricao,
        @NotBlank @Telefone String telefone,
        @Email @Size(max = 160) String email,
        @NotBlank @Size(max = 160) String endereco,
        @NotBlank @Size(max = 10) String numero,
        @Size(max = 80) String complemento,
        @NotBlank @Size(max = 80) String bairro,
        @NotBlank @Size(max = 80) String cidade,
        @NotBlank @Uf String estado,
        @NotBlank @Cep String cep) {
}
