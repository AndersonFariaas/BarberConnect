package com.barberconnect.dto.barbearia;

import com.barberconnect.dto.barbeiro.BarbeiroResponse;
import com.barberconnect.dto.horario.HorarioResponse;
import com.barberconnect.dto.servico.ServicoResponse;
import com.barberconnect.model.StatusBarbearia;
import java.time.Instant;
import java.util.List;

/** Página da barbearia (RF10): serviços e barbeiros ativos, horários e se aceita agendamento (RN11). */
public record BarbeariaDetalheResponse(Long id, String nome, String descricao, String telefone, String email,
                                       EnderecoResponse endereco, String imagem, StatusBarbearia status,
                                       boolean agendavel, String motivoIndisponibilidade,
                                       List<HorarioResponse> horarios, List<ServicoResponse> servicos,
                                       List<BarbeiroResponse> barbeiros, Instant dataCriacao) {
}
