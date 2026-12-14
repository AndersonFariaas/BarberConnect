package com.barberconnect.dto.barbearia;

import java.util.List;

/** Valores existentes para os filtros da pesquisa (somente barbearias ativas). */
public record FiltrosResponse(List<String> cidades, List<Bairro> bairros, List<String> servicos) {

    public record Bairro(String cidade, String bairro) {
    }
}
