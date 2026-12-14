package com.barberconnect.controller;

import com.barberconnect.dto.disponibilidade.AgendaDiaResponse;
import com.barberconnect.dto.disponibilidade.BloqueioRequest;
import com.barberconnect.dto.disponibilidade.BloqueioResponse;
import com.barberconnect.dto.disponibilidade.DiasDisponiveisResponse;
import com.barberconnect.dto.disponibilidade.HorariosLivresResponse;
import com.barberconnect.service.DisponibilidadeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Disponibilidade")
@RestController
@RequestMapping("/api/disponibilidade")
public class DisponibilidadeController {

    private final DisponibilidadeService disponibilidade;

    public DisponibilidadeController(DisponibilidadeService disponibilidade) {
        this.disponibilidade = disponibilidade;
    }

    @Operation(summary = "Horários livres de um barbeiro para um serviço numa data")
    @GetMapping
    public HorariosLivresResponse horariosLivres(@RequestParam Long barbeiroId, @RequestParam Long servicoId,
                                                 @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data) {
        return disponibilidade.horariosLivres(barbeiroId, servicoId, data);
    }

    @Operation(summary = "Dias do mês (AAAA-MM) com pelo menos um horário livre")
    @GetMapping("/dias")
    public DiasDisponiveisResponse dias(@RequestParam Long barbeiroId, @RequestParam Long servicoId,
                                        @RequestParam YearMonth mes) {
        return disponibilidade.diasDisponiveis(barbeiroId, servicoId, mes);
    }

    @Operation(summary = "Linha do tempo do dia (próprio barbeiro ou dono)")
    @GetMapping("/agenda-dia")
    public AgendaDiaResponse agendaDia(@RequestParam Long barbeiroId,
                                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data) {
        return disponibilidade.agendaDia(barbeiroId, data);
    }

    @Operation(summary = "Bloqueios e folgas do período (próprio barbeiro ou dono)")
    @GetMapping("/bloqueios")
    public List<BloqueioResponse> bloqueios(@RequestParam Long barbeiroId,
                                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
                                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim) {
        return disponibilidade.listarBloqueios(barbeiroId, dataInicio, dataFim);
    }

    @Operation(summary = "Cria bloqueio (faixa de horário) ou folga (dia inteiro), até 31 dias")
    @PostMapping("/bloqueios")
    @ResponseStatus(HttpStatus.CREATED)
    public List<BloqueioResponse> criarBloqueios(@Valid @RequestBody BloqueioRequest r) {
        return disponibilidade.criarBloqueios(r);
    }

    @Operation(summary = "Remove um bloqueio ou folga")
    @DeleteMapping("/bloqueios/{id:\\d+}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removerBloqueio(@PathVariable Long id) {
        disponibilidade.removerBloqueio(id);
    }
}
