package com.barberconnect.dto.barbearia;

import com.barberconnect.dto.horario.HorarioResponse;
import com.barberconnect.model.StatusBarbearia;
import java.time.Instant;
import java.util.List;

/** Item das listagens (vitrine e "minhas barbearias"). */
public record BarbeariaResumoResponse(Long id, String nome, String descricao, String telefone, String email,
                                      EnderecoResponse endereco, String imagem, StatusBarbearia status,
                                      boolean agendavel, List<HorarioResponse> horarios, List<String> servicos,
                                      List<String> barbeiros, Instant dataCriacao) {
}
