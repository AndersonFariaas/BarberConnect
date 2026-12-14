package com.barberconnect.mapper;

import com.barberconnect.dto.barbeiro.BarbeiroResponse;
import com.barberconnect.model.Barbeiro;
import com.barberconnect.model.Servico;
import java.util.Comparator;

public final class BarbeiroMapper {

    private BarbeiroMapper() {
    }

    /**
     * @param incluirServicosInativos o proprietário vê todas as associações; o público, só serviços ativos
     */
    public static BarbeiroResponse toResponse(Barbeiro b, boolean incluirServicosInativos) {
        var servicos = b.getServicos().stream()
                .filter(s -> incluirServicosInativos || s.isAtivo())
                .sorted(Comparator.comparing(Servico::getNome))
                .map(s -> new BarbeiroResponse.ServicoResumo(s.getId(), s.getNome(), s.isAtivo()))
                .toList();
        boolean ehProprietario = b.getBarbearia().getProprietario().getId().equals(b.getUsuario().getId());
        return new BarbeiroResponse(b.getId(), b.getBarbearia().getId(), b.getUsuario().getNome(), b.getDescricao(),
                b.getEspecialidade(), b.isAtende(), ehProprietario, servicos);
    }
}
