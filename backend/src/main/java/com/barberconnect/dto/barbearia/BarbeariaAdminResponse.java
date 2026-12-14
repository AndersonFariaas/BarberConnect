package com.barberconnect.dto.barbearia;

import com.barberconnect.model.StatusBarbearia;
import java.time.Instant;

public record BarbeariaAdminResponse(Long id, String nome, String bairro, String cidade, String estado,
                                     StatusBarbearia status, Long proprietarioId, String proprietarioNome,
                                     String proprietarioEmail, Instant dataCriacao) {
}
