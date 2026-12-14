package com.barberconnect.controller;

import com.barberconnect.dto.dashboard.DashboardBarbeiroResponse;
import com.barberconnect.dto.dashboard.DashboardClienteResponse;
import com.barberconnect.dto.dashboard.DashboardProprietarioResponse;
import com.barberconnect.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Dashboards")
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboard;

    public DashboardController(DashboardService dashboard) {
        this.dashboard = dashboard;
    }

    @Operation(summary = "Painel do cliente")
    @PreAuthorize("hasRole('CLIENTE')")
    @GetMapping("/cliente")
    public DashboardClienteResponse cliente() {
        return dashboard.cliente();
    }

    @Operation(summary = "Painel do barbeiro (também para o proprietário que atende)")
    @PreAuthorize("hasAnyRole('BARBEIRO', 'PROPRIETARIO')")
    @GetMapping("/barbeiro")
    public DashboardBarbeiroResponse barbeiro(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data) {
        return dashboard.barbeiro(data);
    }

    @Operation(summary = "Painel do proprietário para uma barbearia")
    @PreAuthorize("hasRole('PROPRIETARIO')")
    @GetMapping("/proprietario")
    public DashboardProprietarioResponse proprietario(@RequestParam Long barbeariaId) {
        return dashboard.proprietario(barbeariaId);
    }
}
