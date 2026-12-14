package com.barberconnect.controller;

import com.barberconnect.dto.barbearia.BarbeariaAdminResponse;
import com.barberconnect.dto.comum.PageResponse;
import com.barberconnect.dto.dashboard.EstatisticasAdminResponse;
import com.barberconnect.model.StatusBarbearia;
import com.barberconnect.service.BarbeariaService;
import com.barberconnect.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Rotas /api/admin/** (também protegidas por URL no SecurityConfig). */
@Tag(name = "Administração")
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final BarbeariaService barbeariaService;
    private final DashboardService dashboard;

    public AdminController(BarbeariaService barbeariaService, DashboardService dashboard) {
        this.barbeariaService = barbeariaService;
        this.dashboard = dashboard;
    }

    @Operation(summary = "Todas as barbearias, com filtros")
    @GetMapping("/barbearias")
    public PageResponse<BarbeariaAdminResponse> barbearias(@RequestParam(required = false) StatusBarbearia status,
                                                           @RequestParam(required = false) String cidade,
                                                           @RequestParam(required = false) String nome,
                                                           Pageable pageable) {
        return barbeariaService.listarAdmin(status, cidade, nome, pageable);
    }

    @Operation(summary = "Estatísticas gerais")
    @GetMapping("/estatisticas")
    public EstatisticasAdminResponse estatisticas() {
        return dashboard.estatisticasAdmin();
    }
}
