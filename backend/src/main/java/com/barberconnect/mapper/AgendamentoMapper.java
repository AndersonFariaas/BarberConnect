package com.barberconnect.mapper;

import com.barberconnect.dto.agendamento.AgendamentoResponse;
import com.barberconnect.dto.agendamento.AgendamentoResponse.Acoes;
import com.barberconnect.model.Agendamento;
import com.barberconnect.model.Barbearia;
import com.barberconnect.model.StatusAgendamento;

public final class AgendamentoMapper {

    private AgendamentoMapper() {
    }

    public static AgendamentoResponse toResponse(Agendamento a, Acoes acoes) {
        Barbearia b = a.getBarbearia();
        var cancelamento = a.getStatus() == StatusAgendamento.CANCELLED
                ? new AgendamentoResponse.Cancelamento(a.getCanceladoPor(), a.getMotivoCancelamento(), a.getDataCancelamento())
                : null;
        return new AgendamentoResponse(a.getId(), a.getData(), a.getHorarioInicio(), a.getHorarioFim(), a.getStatus(),
                a.getPrecoRegistrado(), a.getDuracaoRegistrada(), a.getObservacao(),
                new AgendamentoResponse.BarbeariaInfo(b.getId(), b.getNome(), b.getEndereco() + ", " + b.getNumero(),
                        b.getBairro(), b.getCidade(), b.getTelefone()),
                new AgendamentoResponse.Ref(a.getBarbeiro().getId(), a.getBarbeiro().getUsuario().getNome()),
                new AgendamentoResponse.Ref(a.getServico().getId(), a.getServico().getNome()),
                new AgendamentoResponse.ClienteInfo(a.getCliente().getId(), a.getCliente().getNome(),
                        a.getCliente().getTelefone()),
                cancelamento, acoes, a.getDataCriacao());
    }
}
