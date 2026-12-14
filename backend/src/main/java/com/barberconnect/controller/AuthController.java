package com.barberconnect.controller;

import com.barberconnect.dto.auth.AlterarSenhaRequest;
import com.barberconnect.dto.auth.AuthResponse;
import com.barberconnect.dto.auth.LoginRequest;
import com.barberconnect.dto.auth.MeResponse;
import com.barberconnect.dto.auth.RegisterRequest;
import com.barberconnect.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Autenticação")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** O IP vem do próprio socket: X-Forwarded-For não é confiável sem um proxy conhecido. */
    @Operation(summary = "Cadastro de cliente ou proprietário (com login automático)")
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse cadastrar(@Valid @RequestBody RegisterRequest r, HttpServletRequest requisicao) {
        return authService.cadastrar(r, requisicao.getRemoteAddr());
    }

    @Operation(summary = "Login com e-mail e senha")
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest r, HttpServletRequest requisicao) {
        return authService.login(r, requisicao.getRemoteAddr());
    }

    @Operation(summary = "Usuário autenticado")
    @GetMapping("/me")
    public MeResponse me() {
        return authService.me();
    }

    @Operation(summary = "Troca da própria senha",
            description = "Invalida os tokens emitidos antes da troca e devolve um token novo para a sessão atual.")
    @PatchMapping("/senha")
    public AuthResponse alterarSenha(@Valid @RequestBody AlterarSenhaRequest r) {
        return authService.alterarSenha(r);
    }
}
