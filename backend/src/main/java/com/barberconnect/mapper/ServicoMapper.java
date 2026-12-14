package com.barberconnect.mapper;

import com.barberconnect.dto.servico.ServicoResponse;
import com.barberconnect.model.Servico;

public final class ServicoMapper {

    private ServicoMapper() {
    }

    public static ServicoResponse toResponse(Servico s) {
        return new ServicoResponse(s.getId(), s.getBarbearia().getId(), s.getNome(), s.getDescricao(), s.getPreco(),
                s.getDuracaoMinutos(), s.isAtivo());
    }
}
