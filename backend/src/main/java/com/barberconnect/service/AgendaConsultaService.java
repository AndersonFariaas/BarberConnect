package com.barberconnect.service;

import com.barberconnect.config.AgendaProperties;
import com.barberconnect.model.Agendamento;
import com.barberconnect.model.StatusAgendamento;
import com.barberconnect.repository.AgendamentoRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Consultas somente leitura do módulo de agendamentos usadas pelos outros módulos (desativações,
 * horários, bloqueios e disponibilidade). Existe para que esses módulos não dependam do
 * AgendamentoService, que por sua vez depende deles — evita ciclos entre services.
 */
@Service
@Transactional(readOnly = true)
public class AgendaConsultaService {

    /** Status que ainda vão acontecer e podem ser cancelados. */
    public static final Set<StatusAgendamento> ABERTOS = EnumSet.of(StatusAgendamento.PENDING, StatusAgendamento.CONFIRMED);

    private final AgendamentoRepository agendamentos;
    private final Clock clock;

    public AgendaConsultaService(AgendamentoRepository agendamentos, Clock clock, AgendaProperties agenda) {
        this.agendamentos = agendamentos;
        this.clock = clock.withZone(agenda.fuso());
    }

    public LocalDateTime agora() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }

    public LocalDate hoje() {
        return LocalDate.now(clock);
    }

    private LocalTime horaAtual() {
        return agora().toLocalTime();
    }

    public long contarFuturosDoBarbeiro(Long barbeiroId) {
        return agendamentos.contarFuturosDoBarbeiro(barbeiroId, ABERTOS, hoje(), horaAtual());
    }

    public long contarFuturosDaBarbearia(Long barbeariaId) {
        return agendamentos.contarFuturosDaBarbearia(barbeariaId, ABERTOS, hoje(), horaAtual());
    }

    public long contarFuturosDoCliente(Long clienteId) {
        return agendamentos.contarFuturosDoCliente(clienteId, ABERTOS, hoje(), horaAtual());
    }

    public List<Agendamento> futurosDaBarbearia(Long barbeariaId) {
        return agendamentos.futurosDaBarbearia(barbeariaId, ABERTOS, hoje(), horaAtual());
    }

    /** Agendamentos que ocupam a agenda do barbeiro (todos, exceto CANCELLED — RN30). */
    public List<Agendamento> ocupandoAgendaDoBarbeiro(Long barbeiroId, LocalDate inicio, LocalDate fim) {
        return agendamentos.ocupandoAgendaDoBarbeiro(barbeiroId, inicio, fim, StatusAgendamento.CANCELLED);
    }

    public List<Agendamento> ocupandoAgendaDoClienteNaData(Long clienteId, LocalDate data) {
        return agendamentos.ocupandoAgendaDoClienteNaData(clienteId, data, StatusAgendamento.CANCELLED);
    }
}
