package com.barberconnect.controller;

import com.barberconnect.dto.servico.ServicoRequest;
import com.barberconnect.dto.servico.ServicoResponse;
import com.barberconnect.service.ServicoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Serviços")
@RestController
@RequestMapping("/api/servicos")
public class ServicoController {

    private final ServicoService servicoService;

    public ServicoController(ServicoService servicoService) {
        this.servicoService = servicoService;
    }

    @Operation(summary = "Serviços de uma barbearia; com barbeiroId, só os que ele executa")
    @GetMapping
    public List<ServicoResponse> listar(@RequestParam Long barbeariaId, @RequestParam(required = false) Long barbeiroId,
                                        @RequestParam(defaultValue = "false") boolean incluirInativos) {
        return servicoService.listar(barbeariaId, barbeiroId, incluirInativos);
    }

    @Operation(summary = "Detalhe de um serviço")
    @GetMapping("/{id:\\d+}")
    public ServicoResponse detalhar(@PathVariable Long id) {
        return servicoService.detalhar(id);
    }

    @Operation(summary = "Cria um serviço (dono)")
    @PostMapping
    public ResponseEntity<ServicoResponse> criar(@Valid @RequestBody ServicoRequest r) {
        ServicoResponse criado = servicoService.criar(r);
        return ResponseEntity.created(Localizacao.de(criado.id())).body(criado);
    }

    @Operation(summary = "Atualiza um serviço (não altera agendamentos existentes)")
    @PutMapping("/{id:\\d+}")
    public ServicoResponse atualizar(@PathVariable Long id, @Valid @RequestBody ServicoRequest r) {
        return servicoService.atualizar(id, r);
    }

    @Operation(summary = "Desativa um serviço (dono)")
    @DeleteMapping("/{id:\\d+}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desativar(@PathVariable Long id) {
        servicoService.desativar(id);
    }
}
