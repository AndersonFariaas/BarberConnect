package com.barberconnect.controller;

import com.barberconnect.dto.horario.HorarioRequest;
import com.barberconnect.dto.horario.HorarioResponse;
import com.barberconnect.service.HorarioFuncionamentoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Horários de funcionamento")
@RestController
@RequestMapping("/api/horarios-funcionamento")
public class HorarioFuncionamentoController {

    private final HorarioFuncionamentoService horarioService;

    public HorarioFuncionamentoController(HorarioFuncionamentoService horarioService) {
        this.horarioService = horarioService;
    }

    @Operation(summary = "Semana de funcionamento de uma barbearia")
    @GetMapping
    public List<HorarioResponse> listar(@RequestParam Long barbeariaId) {
        return horarioService.listar(barbeariaId);
    }

    @Operation(summary = "Cria o horário de um dia da semana (dono)")
    @PostMapping
    public ResponseEntity<HorarioResponse> criar(@Valid @RequestBody HorarioRequest r) {
        HorarioResponse criado = horarioService.criar(r);
        return ResponseEntity.created(Localizacao.de(criado.id())).body(criado);
    }

    @Operation(summary = "Atualiza (recusado se deixar agendamentos fora do expediente)")
    @PutMapping("/{id:\\d+}")
    public HorarioResponse atualizar(@PathVariable Long id, @Valid @RequestBody HorarioRequest r) {
        return horarioService.atualizar(id, r);
    }
}
