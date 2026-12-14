package com.barberconnect.mapper;

import com.barberconnect.dto.horario.HorarioResponse;
import com.barberconnect.model.HorarioFuncionamento;

public final class HorarioMapper {

    private HorarioMapper() {
    }

    public static HorarioResponse toResponse(HorarioFuncionamento h) {
        return new HorarioResponse(h.getId(), h.getBarbearia().getId(), h.getDiaSemana(), h.getHoraAbertura(),
                h.getHoraFechamento(), h.getIntervaloInicio(), h.getIntervaloFim(), h.isAtivo());
    }
}
