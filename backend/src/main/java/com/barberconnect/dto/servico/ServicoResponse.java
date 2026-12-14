package com.barberconnect.dto.servico;

import java.math.BigDecimal;

public record ServicoResponse(Long id, Long barbeariaId, String nome, String descricao, BigDecimal preco,
                              Integer duracaoMinutos, boolean ativo) {
}
