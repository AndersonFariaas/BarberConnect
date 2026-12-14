package com.barberconnect.service;

import com.barberconnect.dto.barbearia.BarbeariaDetalheResponse;
import com.barberconnect.dto.barbearia.BarbeariaResumoResponse;
import com.barberconnect.dto.barbearia.FiltrosResponse;
import com.barberconnect.dto.barbeiro.BarbeiroResponse;
import com.barberconnect.dto.comum.PageResponse;
import com.barberconnect.dto.horario.HorarioResponse;
import com.barberconnect.mapper.BarbeariaMapper;
import com.barberconnect.mapper.BarbeiroMapper;
import com.barberconnect.mapper.HorarioMapper;
import com.barberconnect.mapper.ServicoMapper;
import com.barberconnect.model.Barbearia;
import com.barberconnect.model.Barbeiro;
import com.barberconnect.model.HorarioFuncionamento;
import com.barberconnect.model.Servico;
import com.barberconnect.model.StatusBarbearia;
import com.barberconnect.repository.BarbeariaRepository;
import com.barberconnect.validation.Normalizacao;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Consultas de leitura das barbearias (vitrine pública e "minhas barbearias"). Monta cada página
 * com quatro consultas em lote (barbearias, horários, serviços e barbeiros), sem N+1 (RNF05).
 */
@Service
@Transactional(readOnly = true)
public class VitrineService {

    private static final Set<String> ORDENACOES = Set.of("nome", "cidade", "dataCriacao");
    private static final int LIMITE_DESTAQUES = 6;

    private final BarbeariaRepository barbearias;
    private final BarbeariaService barbeariaService;
    private final HorarioFuncionamentoService horarioService;
    private final ServicoService servicoService;
    private final BarbeiroService barbeiroService;
    private final AutorizacaoService autorizacao;

    public VitrineService(BarbeariaRepository barbearias, BarbeariaService barbeariaService,
                          HorarioFuncionamentoService horarioService, ServicoService servicoService,
                          BarbeiroService barbeiroService, AutorizacaoService autorizacao) {
        this.barbearias = barbearias;
        this.barbeariaService = barbeariaService;
        this.horarioService = horarioService;
        this.servicoService = servicoService;
        this.barbeiroService = barbeiroService;
        this.autorizacao = autorizacao;
    }

    /** RF09: barbearias ATIVA por nome, cidade, bairro e serviço, paginadas. */
    public PageResponse<BarbeariaResumoResponse> pesquisar(String nome, String cidade, String bairro, String servico,
                                                           Pageable pageable) {
        Pageable pagina = Paginacao.validar(pageable, ORDENACOES, Sort.by("nome"));
        Specification<Barbearia> filtro = (raiz, consulta, cb) -> {
            List<Predicate> condicoes = new ArrayList<>();
            condicoes.add(cb.equal(raiz.get("status"), StatusBarbearia.ATIVA));
            if (Normalizacao.texto(nome) != null) {
                condicoes.add(cb.like(raiz.get("nome"), contendo(nome), '\\'));
            }
            if (Normalizacao.texto(cidade) != null) {
                condicoes.add(cb.equal(raiz.get("cidade"), cidade.trim()));
            }
            if (Normalizacao.texto(bairro) != null) {
                condicoes.add(cb.equal(raiz.get("bairro"), bairro.trim()));
            }
            if (Normalizacao.texto(servico) != null) {
                Subquery<Long> sub = consulta.subquery(Long.class);
                Root<Servico> s = sub.from(Servico.class);
                sub.select(s.get("id")).where(
                        cb.equal(s.get("barbearia"), raiz),
                        cb.isTrue(s.get("ativo")),
                        cb.like(s.get("nome"), contendo(servico), '\\'));
                condicoes.add(cb.exists(sub));
            }
            return cb.and(condicoes.toArray(Predicate[]::new));
        };
        Page<Barbearia> resultado = barbearias.findAll(filtro, pagina);
        return PageResponse.de(resultado, resumir(resultado.getContent()));
    }

    /** RN12: até 6 barbearias agendáveis, das mais recentes para as mais antigas. */
    public List<BarbeariaResumoResponse> destaques() {
        return resumir(barbearias.destaques(StatusBarbearia.ATIVA, PageRequest.of(0, LIMITE_DESTAQUES)));
    }

    public FiltrosResponse filtros() {
        List<FiltrosResponse.Bairro> bairros = barbearias.bairros(StatusBarbearia.ATIVA).stream()
                .map(linha -> new FiltrosResponse.Bairro((String) linha[0], (String) linha[1]))
                .toList();
        return new FiltrosResponse(barbearias.cidades(StatusBarbearia.ATIVA), bairros, servicoService.nomesAtivos());
    }

    /** Barbearias do proprietário, em qualquer status. */
    public List<BarbeariaResumoResponse> minhas() {
        return resumir(barbearias.findByProprietarioIdOrderByNomeAsc(autorizacao.usuario().id()));
    }

    /** RF10: dados, serviços ativos, barbeiros que atendem, horários e se aceita agendamento (RN11). */
    public BarbeariaDetalheResponse detalhar(Long id) {
        Barbearia barbearia = barbeariaService.buscarVisivel(id);
        List<Long> ids = List.of(id);
        List<HorarioFuncionamento> horarios = horarioService.dasBarbearias(ids);
        List<Servico> servicos = servicoService.ativosDasBarbearias(ids);
        List<Barbeiro> barbeiros = barbeiroService.atendendoNas(ids).stream()
                .sorted(Comparator.comparing(b -> b.getUsuario().getNome()))
                .toList();
        String motivo = motivoIndisponibilidade(barbearia, horarios, barbeiros);
        List<BarbeiroResponse> barbeirosResposta = barbeiros.stream().map(b -> BarbeiroMapper.toResponse(b, false)).toList();
        return BarbeariaMapper.toDetalhe(barbearia, motivo == null, motivo,
                horarios.stream().map(HorarioMapper::toResponse).toList(),
                servicos.stream().map(ServicoMapper::toResponse).toList(), barbeirosResposta);
    }

    // ------------------------------------------------------------------ montagem em lote

    private List<BarbeariaResumoResponse> resumir(List<Barbearia> lista) {
        if (lista.isEmpty()) {
            return List.of();
        }
        List<Long> ids = lista.stream().map(Barbearia::getId).toList();
        Set<Long> agendaveis = barbearias.idsAgendaveis(ids, StatusBarbearia.ATIVA);
        Map<Long, List<HorarioResponse>> horarios = horarioService.dasBarbearias(ids).stream()
                .collect(Collectors.groupingBy(h -> h.getBarbearia().getId(),
                        Collectors.mapping(HorarioMapper::toResponse, Collectors.toList())));
        Map<Long, List<String>> servicos = servicoService.ativosDasBarbearias(ids).stream()
                .collect(Collectors.groupingBy(s -> s.getBarbearia().getId(),
                        Collectors.mapping(Servico::getNome, Collectors.toList())));
        Map<Long, List<String>> barbeiros = barbeiroService.atendendoNas(ids).stream()
                .collect(Collectors.groupingBy(b -> b.getBarbearia().getId(),
                        Collectors.mapping(b -> b.getUsuario().getNome(), Collectors.toList())));
        return lista.stream()
                .map(b -> BarbeariaMapper.toResumo(b, agendaveis.contains(b.getId()),
                        horarios.getOrDefault(b.getId(), List.of()),
                        servicos.getOrDefault(b.getId(), List.of()),
                        barbeiros.getOrDefault(b.getId(), List.of()).stream().sorted().toList()))
                .toList();
    }

    /** RN11: o motivo é exibido na página e o botão de agendar fica desabilitado. Nulo = agendável. */
    static String motivoIndisponibilidade(Barbearia barbearia, List<HorarioFuncionamento> horarios,
                                          List<Barbeiro> barbeiros) {
        if (barbearia.getStatus() != StatusBarbearia.ATIVA) {
            return "Esta barbearia não está recebendo agendamentos no momento.";
        }
        if (horarios.stream().noneMatch(HorarioFuncionamento::isAtivo)) {
            return "A barbearia ainda não definiu o horário de funcionamento.";
        }
        boolean temProfissional = barbeiros.stream()
                .anyMatch(b -> b.isAtende() && b.getServicos().stream().anyMatch(Servico::isAtivo));
        if (!temProfissional) {
            return "A barbearia ainda não tem profissionais disponíveis para agendamento.";
        }
        return null;
    }

    private static String contendo(String termo) {
        return "%" + Especificacoes.escaparLike(termo.trim()) + "%";
    }
}
