package com.barberconnect.mapper;

import com.barberconnect.dto.barbearia.BarbeariaAdminResponse;
import com.barberconnect.dto.barbearia.BarbeariaDetalheResponse;
import com.barberconnect.dto.barbearia.BarbeariaResumoResponse;
import com.barberconnect.dto.barbearia.EnderecoResponse;
import com.barberconnect.dto.barbeiro.BarbeiroResponse;
import com.barberconnect.dto.horario.HorarioResponse;
import com.barberconnect.dto.servico.ServicoResponse;
import com.barberconnect.model.Barbearia;
import java.util.List;

public final class BarbeariaMapper {

    private BarbeariaMapper() {
    }

    public static EnderecoResponse endereco(Barbearia b) {
        return new EnderecoResponse(b.getEndereco(), b.getNumero(), b.getComplemento(), b.getBairro(), b.getCidade(),
                b.getEstado(), b.getCep());
    }

    public static BarbeariaResumoResponse toResumo(Barbearia b, boolean agendavel, List<HorarioResponse> horarios,
                                                   List<String> servicos, List<String> barbeiros) {
        return new BarbeariaResumoResponse(b.getId(), b.getNome(), b.getDescricao(), b.getTelefone(), b.getEmail(),
                endereco(b), b.getImagem(), b.getStatus(), agendavel, horarios, servicos, barbeiros, b.getDataCriacao());
    }

    public static BarbeariaDetalheResponse toDetalhe(Barbearia b, boolean agendavel, String motivo,
                                                     List<HorarioResponse> horarios, List<ServicoResponse> servicos,
                                                     List<BarbeiroResponse> barbeiros) {
        return new BarbeariaDetalheResponse(b.getId(), b.getNome(), b.getDescricao(), b.getTelefone(), b.getEmail(),
                endereco(b), b.getImagem(), b.getStatus(), agendavel, motivo, horarios, servicos, barbeiros,
                b.getDataCriacao());
    }

    public static BarbeariaAdminResponse toAdmin(Barbearia b) {
        return new BarbeariaAdminResponse(b.getId(), b.getNome(), b.getBairro(), b.getCidade(), b.getEstado(),
                b.getStatus(), b.getProprietario().getId(), b.getProprietario().getNome(),
                b.getProprietario().getEmail(), b.getDataCriacao());
    }
}
