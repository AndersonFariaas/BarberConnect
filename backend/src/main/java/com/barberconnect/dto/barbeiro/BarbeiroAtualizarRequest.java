package com.barberconnect.dto.barbeiro;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Proprietário: descrição, especialidade, serviços e ativo. Próprio barbeiro: só descrição e
 * especialidade (RN18). Campos nulos ficam como estão.
 */
public record BarbeiroAtualizarRequest(
        @Size(max = 500) String descricao,
        @Size(max = 100) String especialidade,
        List<@NotNull Long> servicoIds,
        Boolean ativo) {
}
