package com.barberconnect.controller;

import com.barberconnect.dto.agendamento.AgendamentoRequest;
import com.barberconnect.dto.agendamento.AgendamentoResponse;
import com.barberconnect.dto.agendamento.CancelamentoRequest;
import com.barberconnect.dto.agendamento.ReagendamentoRequest;
import com.barberconnect.dto.agendamento.StatusAtendimentoRequest;
import com.barberconnect.dto.comum.PageResponse;
import com.barberconnect.model.StatusAgendamento;
import com.barberconnect.service.AgendamentoService;
import com.barberconnect.service.AgendamentoService.Periodo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Agendamentos")
@RestController
@RequestMapping("/api/agendamentos")
public class AgendamentoController {

    private final AgendamentoService agendamentoService;

    public AgendamentoController(AgendamentoService agendamentoService) {
        this.agendamentoService = agendamentoService;
    }

    @Operation(summary = "Agendamentos do usuário (escopo automático pelo perfil)")
    @GetMapping
    public PageResponse<AgendamentoResponse> listar(
            @RequestParam(required = false) Periodo periodo,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @RequestParam(required = false) StatusAgendamento status,
            @RequestParam(required = false) Long barbeariaId,
            @RequestParam(required = false) Long barbeiroId,
            Pageable pageable) {
        return agendamentoService.listar(
                new AgendamentoService.Filtro(periodo, dataInicio, dataFim, status, barbeariaId, barbeiroId), pageable);
    }

    @Operation(summary = "Detalhe (participante, dono da barbearia ou ADMIN)")
    @GetMapping("/{id:\\d+}")
    public AgendamentoResponse detalhar(@PathVariable Long id) {
        return agendamentoService.detalhar(id);
    }

    @Operation(summary = "Agenda um horário (CLIENTE) — nasce CONFIRMED")
    @PreAuthorize("hasRole('CLIENTE')")
    @PostMapping
    public ResponseEntity<AgendamentoResponse> criar(@Valid @RequestBody AgendamentoRequest r) {
        AgendamentoResponse criado = agendamentoService.criar(r);
        return ResponseEntity.created(Localizacao.de(criado.id())).body(criado);
    }

    @Operation(summary = "Reagenda data e horário (cliente no prazo ou dono da barbearia)")
    @PutMapping("/{id:\\d+}")
    public AgendamentoResponse reagendar(@PathVariable Long id, @Valid @RequestBody ReagendamentoRequest r) {
        return agendamentoService.reagendar(id, r);
    }

    @Operation(summary = "Cancela (motivo obrigatório, exceto para o cliente)")
    @PatchMapping("/{id:\\d+}/cancelar")
    public AgendamentoResponse cancelar(@PathVariable Long id,
                                        @Valid @RequestBody(required = false) CancelamentoRequest r) {
        return agendamentoService.cancelar(id, r);
    }

    @Operation(summary = "Registra conclusão ou falta (barbeiro do atendimento ou dono)")
    @PatchMapping("/{id:\\d+}/status")
    public AgendamentoResponse atualizarStatus(@PathVariable Long id, @Valid @RequestBody StatusAtendimentoRequest r) {
        return agendamentoService.atualizarStatus(id, r);
    }
}
