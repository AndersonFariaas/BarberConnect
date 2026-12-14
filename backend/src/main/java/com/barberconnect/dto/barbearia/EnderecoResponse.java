package com.barberconnect.dto.barbearia;

public record EnderecoResponse(String endereco, String numero, String complemento, String bairro, String cidade,
                               String estado, String cep) {
}
