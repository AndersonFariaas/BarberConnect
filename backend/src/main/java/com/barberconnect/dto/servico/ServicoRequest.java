package com.barberconnect.dto.servico;

import com.barberconnect.validation.DuracaoServico;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** RN16. Na criação, barbeariaId é obrigatório; na edição é ignorado e "ativo" permite reativar. */
public record ServicoRequest(
        Long barbeariaId,
        @NotBlank @Size(max = 100) String nome,
        @Size(max = 500) String descricao,
        @NotNull @DecimalMin(value = "0.00", message = "deve ser maior ou igual a 0") @Digits(integer = 8, fraction = 2)
        BigDecimal preco,
        @NotNull @DuracaoServico Integer duracaoMinutos,
        Boolean ativo) {
}
