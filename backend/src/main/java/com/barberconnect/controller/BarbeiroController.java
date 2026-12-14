package com.barberconnect.controller;

import com.barberconnect.dto.barbeiro.BarbeiroAtualizarRequest;
import com.barberconnect.dto.barbeiro.BarbeiroCriarRequest;
import com.barberconnect.dto.barbeiro.BarbeiroResponse;
import com.barberconnect.service.BarbeiroService;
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

@Tag(name = "Barbeiros")
@RestController
@RequestMapping("/api/barbeiros")
public class BarbeiroController {

    private final BarbeiroService barbeiroService;

    public BarbeiroController(BarbeiroService barbeiroService) {
        this.barbeiroService = barbeiroService;
    }

    @Operation(summary = "Barbeiros de uma barbearia (inativos só para o dono)")
    @GetMapping
    public List<BarbeiroResponse> listar(@RequestParam Long barbeariaId,
                                         @RequestParam(defaultValue = "false") boolean incluirInativos) {
        return barbeiroService.listar(barbeariaId, incluirInativos);
    }

    @Operation(summary = "Detalhe de um barbeiro")
    @GetMapping("/{id:\\d+}")
    public BarbeiroResponse detalhar(@PathVariable Long id) {
        return barbeiroService.detalhar(id);
    }

    @Operation(summary = "Cadastra um barbeiro ou vincula o próprio proprietário (dono)")
    @PostMapping
    public ResponseEntity<BarbeiroResponse> criar(@Valid @RequestBody BarbeiroCriarRequest r) {
        BarbeiroResponse criado = barbeiroService.criar(r);
        return ResponseEntity.created(Localizacao.de(criado.id())).body(criado);
    }

    @Operation(summary = "Atualiza (dono: tudo; o próprio barbeiro: descrição e especialidade)")
    @PutMapping("/{id:\\d+}")
    public BarbeiroResponse atualizar(@PathVariable Long id, @Valid @RequestBody BarbeiroAtualizarRequest r) {
        return barbeiroService.atualizar(id, r);
    }

    @Operation(summary = "Desativa (dono; recusado com agendamentos futuros)")
    @DeleteMapping("/{id:\\d+}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desativar(@PathVariable Long id) {
        barbeiroService.desativar(id);
    }
}
