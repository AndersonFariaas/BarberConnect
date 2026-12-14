package com.barberconnect.mapper;

import com.barberconnect.dto.disponibilidade.BloqueioResponse;
import com.barberconnect.model.Disponibilidade;

public final class DisponibilidadeMapper {

    private DisponibilidadeMapper() {
    }

    public static BloqueioResponse toResponse(Disponibilidade d) {
        return new BloqueioResponse(d.getId(), d.getBarbeiro().getId(), d.getData(), d.getTipo(), d.getHoraInicio(),
                d.getHoraFim(), d.getMotivo(), d.getCriadoPor().getNome(), d.getDataCriacao());
    }
}
