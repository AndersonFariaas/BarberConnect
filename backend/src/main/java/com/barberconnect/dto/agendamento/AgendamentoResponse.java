package com.barberconnect.dto.agendamento;

import com.barberconnect.model.CanceladoPor;
import com.barberconnect.model.StatusAgendamento;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Agendamento com o snapshot de preço e duração. Do cliente, expõe só nome e telefone (LGPD).
 * "acoes" diz o que o usuário da requisição pode fazer agora, para o frontend habilitar botões.
 */
public record AgendamentoResponse(Long id, LocalDate data, LocalTime horarioInicio, LocalTime horarioFim,
                                  StatusAgendamento status, BigDecimal preco, Integer duracaoMinutos,
                                  String observacao, BarbeariaInfo barbearia, Ref barbeiro, Ref servico,
                                  ClienteInfo cliente, Cancelamento cancelamento, Acoes acoes,
                                  Instant dataCriacao) {

    public record Ref(Long id, String nome) {
    }

    public record BarbeariaInfo(Long id, String nome, String endereco, String bairro, String cidade, String telefone) {
    }

    public record ClienteInfo(Long id, String nome, String telefone) {
    }

    public record Cancelamento(CanceladoPor canceladoPor, String motivo, Instant data) {
    }

    public record Acoes(boolean podeCancelar, boolean podeReagendar, boolean podeAtualizarStatus) {
    }
}
