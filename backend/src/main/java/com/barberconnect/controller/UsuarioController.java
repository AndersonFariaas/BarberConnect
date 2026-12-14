package com.barberconnect.controller;

import com.barberconnect.dto.comum.PageResponse;
import com.barberconnect.dto.usuario.PerfilRequest;
import com.barberconnect.dto.usuario.SenhaProvisoriaRequest;
import com.barberconnect.dto.usuario.UsuarioAtualizarRequest;
import com.barberconnect.dto.usuario.UsuarioCriarRequest;
import com.barberconnect.dto.usuario.UsuarioResponse;
import com.barberconnect.model.Role;
import com.barberconnect.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Usuários")
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @Operation(summary = "Lista usuários (ADMIN)")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public PageResponse<UsuarioResponse> listar(@RequestParam(required = false) String busca,
                                                @RequestParam(required = false) Role role,
                                                @RequestParam(required = false) Boolean ativo, Pageable pageable) {
        return usuarioService.listar(busca, role, ativo, pageable);
    }

    @Operation(summary = "Detalhe de um usuário (ADMIN)")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{id:\\d+}")
    public UsuarioResponse detalhar(@PathVariable Long id) {
        return usuarioService.detalhar(id);
    }

    @Operation(summary = "Cria cliente, proprietário ou administrador com senha provisória (ADMIN)")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<UsuarioResponse> criar(@Valid @RequestBody UsuarioCriarRequest r) {
        UsuarioResponse criado = usuarioService.criar(r);
        return ResponseEntity.created(Localizacao.de(criado.id())).body(criado);
    }

    @Operation(summary = "Atualiza nome, e-mail, telefone e situação (ADMIN)")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id:\\d+}")
    public UsuarioResponse atualizar(@PathVariable Long id, @Valid @RequestBody UsuarioAtualizarRequest r) {
        return usuarioService.atualizar(id, r);
    }

    @Operation(summary = "Desativa um usuário (ADMIN)")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id:\\d+}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desativar(@PathVariable Long id) {
        usuarioService.desativar(id);
    }

    @Operation(summary = "Define uma senha provisória (ADMIN)")
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{id:\\d+}/senha-provisoria")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void senhaProvisoria(@PathVariable Long id, @Valid @RequestBody SenhaProvisoriaRequest r) {
        usuarioService.definirSenhaProvisoria(id, r);
    }

    @Operation(summary = "Atualiza o próprio nome e telefone")
    @PutMapping("/me")
    public UsuarioResponse atualizarPerfil(@Valid @RequestBody PerfilRequest r) {
        return usuarioService.atualizarPerfil(r);
    }
}
