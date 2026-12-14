package com.barberconnect.controller;

import com.barberconnect.dto.barbearia.BarbeariaDetalheResponse;
import com.barberconnect.dto.barbearia.BarbeariaRequest;
import com.barberconnect.dto.barbearia.BarbeariaResumoResponse;
import com.barberconnect.dto.barbearia.FiltrosResponse;
import com.barberconnect.dto.barbearia.StatusRequest;
import com.barberconnect.dto.comum.PageResponse;
import com.barberconnect.model.Barbearia;
import com.barberconnect.service.BarbeariaService;
import com.barberconnect.service.VitrineService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "Barbearias")
@RestController
@RequestMapping("/api/barbearias")
public class BarbeariaController {

    private final BarbeariaService barbeariaService;
    private final VitrineService vitrine;

    public BarbeariaController(BarbeariaService barbeariaService, VitrineService vitrine) {
        this.barbeariaService = barbeariaService;
        this.vitrine = vitrine;
    }

    @Operation(summary = "Pesquisa barbearias ativas (nome, cidade, bairro, serviço)")
    @GetMapping
    public PageResponse<BarbeariaResumoResponse> pesquisar(@RequestParam(required = false) String nome,
                                                           @RequestParam(required = false) String cidade,
                                                           @RequestParam(required = false) String bairro,
                                                           @RequestParam(required = false) String servico,
                                                           Pageable pageable) {
        return vitrine.pesquisar(nome, cidade, bairro, servico, pageable);
    }

    @Operation(summary = "Até 6 barbearias agendáveis mais recentes")
    @GetMapping("/destaques")
    public List<BarbeariaResumoResponse> destaques() {
        return vitrine.destaques();
    }

    @Operation(summary = "Valores para os filtros da pesquisa")
    @GetMapping("/filtros")
    public FiltrosResponse filtros() {
        return vitrine.filtros();
    }

    @Operation(summary = "Barbearias do proprietário autenticado")
    @PreAuthorize("hasRole('PROPRIETARIO')")
    @GetMapping("/minhas")
    public List<BarbeariaResumoResponse> minhas() {
        return vitrine.minhas();
    }

    @Operation(summary = "Detalhe de uma barbearia")
    @GetMapping("/{id:\\d+}")
    public BarbeariaDetalheResponse detalhar(@PathVariable Long id) {
        return vitrine.detalhar(id);
    }

    @Operation(summary = "Cria uma barbearia (PROPRIETARIO)")
    @PreAuthorize("hasRole('PROPRIETARIO')")
    @PostMapping
    public ResponseEntity<BarbeariaDetalheResponse> criar(@Valid @RequestBody BarbeariaRequest r) {
        Barbearia criada = barbeariaService.criar(r);
        return ResponseEntity.created(Localizacao.de(criada.getId())).body(vitrine.detalhar(criada.getId()));
    }

    @Operation(summary = "Atualiza os dados (dono ou ADMIN)")
    @PutMapping("/{id:\\d+}")
    public BarbeariaDetalheResponse atualizar(@PathVariable Long id, @Valid @RequestBody BarbeariaRequest r) {
        barbeariaService.atualizar(id, r);
        return vitrine.detalhar(id);
    }

    @Operation(summary = "Inativa (dono; recusado com agendamentos futuros)")
    @DeleteMapping("/{id:\\d+}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void inativar(@PathVariable Long id) {
        barbeariaService.inativar(id);
    }

    @Operation(summary = "Altera o status (dono: ATIVA/INATIVA; ADMIN: SUSPENSA/ATIVA com motivo)")
    @PatchMapping("/{id:\\d+}/status")
    public BarbeariaDetalheResponse alterarStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest r) {
        barbeariaService.alterarStatus(id, r);
        return vitrine.detalhar(id);
    }

    @Operation(summary = "Envia a imagem de apresentação (JPEG, PNG ou WebP, até 2 MB)")
    @PostMapping(path = "/{id:\\d+}/imagem", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public BarbeariaDetalheResponse imagem(@PathVariable Long id, @RequestPart("arquivo") MultipartFile arquivo) {
        barbeariaService.atualizarImagem(id, arquivo);
        return vitrine.detalhar(id);
    }
}
