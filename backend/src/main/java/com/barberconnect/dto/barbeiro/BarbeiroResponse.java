package com.barberconnect.dto.barbeiro;

import java.util.List;

public record BarbeiroResponse(Long id, Long barbeariaId, String nome, String descricao, String especialidade,
                               boolean ativo, boolean proprietario, List<ServicoResumo> servicos) {

    public record ServicoResumo(Long id, String nome, boolean ativo) {
    }
}
