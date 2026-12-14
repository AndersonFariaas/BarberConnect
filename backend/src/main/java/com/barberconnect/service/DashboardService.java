package com.barberconnect.service;

import static com.barberconnect.service.AgendamentoSpecs.aPartirDe;
import static com.barberconnect.service.AgendamentoSpecs.ate;
import static com.barberconnect.service.AgendamentoSpecs.comStatus;
import static com.barberconnect.service.AgendamentoSpecs.daBarbearia;
import static com.barberconnect.service.AgendamentoSpecs.doCliente;
import static com.barberconnect.service.AgendamentoSpecs.doUsuarioBarbeiro;
import static com.barberconnect.service.AgendamentoSpecs.futuros;
import static com.barberconnect.service.AgendamentoSpecs.historico;
import static com.barberconnect.service.AgendamentoSpecs.naoCancelado;
import static com.barberconnect.service.AgendamentoSpecs.todos;

import com.barberconnect.config.AgendaProperties;
import com.barberconnect.dto.dashboard.DashboardBarbeiroResponse;
import com.barberconnect.dto.dashboard.DashboardClienteResponse;
import com.barberconnect.dto.dashboard.DashboardProprietarioResponse;
import com.barberconnect.dto.dashboard.EstatisticasAdminResponse;
import com.barberconnect.exception.RecursoNaoEncontradoException;
import com.barberconnect.model.Agendamento;
import com.barberconnect.model.Barbearia;
import com.barberconnect.model.Role;
import com.barberconnect.model.StatusAgendamento;
import com.barberconnect.model.StatusBarbearia;
import com.barberconnect.repository.AgendamentoRepository;
import com.barberconnect.repository.BarbeariaRepository;
import com.barberconnect.repository.BarbeiroRepository;
import com.barberconnect.repository.ServicoRepository;
import com.barberconnect.repository.UsuarioRepository;
import com.barberconnect.security.UsuarioAutenticado;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dashboards e estatísticas (RF07, RF18, RF27, RF29): somente leitura e somente dados reais.
 * Exceção documentada à regra "cada service usa o seu repositório": agrega contagens de vários módulos.
 */
@Service
@Transactional(readOnly = true)
public class DashboardService {

    private static final int LIMITE_LISTAS = 5;
    private static final int LIMITE_DIA = 100;
    private static final Sort CRONOLOGICA = Sort.by("data", "horarioInicio");

    private final AgendamentoRepository agendamentos;
    private final AgendamentoService agendamentoService;
    private final BarbeariaService barbeariaService;
    private final BarbeiroService barbeiroService;
    private final DisponibilidadeService disponibilidadeService;
    private final BarbeiroRepository barbeiros;
    private final ServicoRepository servicos;
    private final UsuarioRepository usuarios;
    private final BarbeariaRepository barbearias;
    private final AutorizacaoService autorizacao;
    private final AgendaConsultaService agenda;
    private final AgendaProperties propriedades;

    public DashboardService(AgendamentoRepository agendamentos, AgendamentoService agendamentoService,
                            BarbeariaService barbeariaService, BarbeiroService barbeiroService,
                            DisponibilidadeService disponibilidadeService, BarbeiroRepository barbeiros,
                            ServicoRepository servicos, UsuarioRepository usuarios, BarbeariaRepository barbearias,
                            AutorizacaoService autorizacao, AgendaConsultaService agenda,
                            AgendaProperties propriedades) {
        this.agendamentos = agendamentos;
        this.agendamentoService = agendamentoService;
        this.barbeariaService = barbeariaService;
        this.barbeiroService = barbeiroService;
        this.disponibilidadeService = disponibilidadeService;
        this.barbeiros = barbeiros;
        this.servicos = servicos;
        this.usuarios = usuarios;
        this.barbearias = barbearias;
        this.autorizacao = autorizacao;
        this.agenda = agenda;
        this.propriedades = propriedades;
    }

    public DashboardClienteResponse cliente() {
        UsuarioAutenticado eu = autorizacao.usuario();
        LocalDateTime agora = agenda.agora();
        Specification<Agendamento> futurosDoCliente = todos(doCliente(eu.id()),
                futuros(agora.toLocalDate(), agora.toLocalTime()));
        List<Agendamento> proximo = agendamentos.findAll(futurosDoCliente, PageRequest.of(0, 1, CRONOLOGICA)).getContent();
        List<Agendamento> ultimos = agendamentos.findAll(
                todos(doCliente(eu.id()), historico(agora.toLocalDate(), agora.toLocalTime())),
                PageRequest.of(0, LIMITE_LISTAS, CRONOLOGICA.descending())).getContent();
        return new DashboardClienteResponse(
                proximo.isEmpty() ? null : agendamentoService.paraResposta(proximo).get(0),
                agendamentos.count(futurosDoCliente), propriedades.maxFuturosPorCliente(),
                agendamentoService.paraResposta(ultimos));
    }

    /** Para o usuário BARBEIRO (ou o proprietário que também atende): todos os seus perfis de barbeiro. */
    public DashboardBarbeiroResponse barbeiro(LocalDate data) {
        UsuarioAutenticado eu = autorizacao.usuario();
        if (barbeiroService.doUsuario(eu.id()).isEmpty()) {
            throw new RecursoNaoEncontradoException("Você não tem perfil de barbeiro.");
        }
        LocalDateTime agora = agenda.agora();
        LocalDate dia = data == null ? agora.toLocalDate() : data;
        List<Agendamento> doDia = agendamentos.findAll(
                todos(doUsuarioBarbeiro(eu.id()), aPartirDe(dia), ate(dia), naoCancelado()),
                PageRequest.of(0, LIMITE_DIA, CRONOLOGICA)).getContent();
        List<Agendamento> proximos = agendamentos.findAll(
                todos(doUsuarioBarbeiro(eu.id()), futuros(agora.toLocalDate(), agora.toLocalTime())),
                PageRequest.of(0, LIMITE_LISTAS, CRONOLOGICA)).getContent();
        YearMonth mes = YearMonth.from(agora);
        long concluidos = agendamentos.count(todos(doUsuarioBarbeiro(eu.id()), comStatus(StatusAgendamento.COMPLETED),
                aPartirDe(mes.atDay(1)), ate(mes.atEndOfMonth())));
        return new DashboardBarbeiroResponse(dia, agendamentoService.paraResposta(doDia),
                agendamentoService.paraResposta(proximos), concluidos,
                disponibilidadeService.futurosDoUsuarioBarbeiro(eu.id()));
    }

    public DashboardProprietarioResponse proprietario(Long barbeariaId) {
        Barbearia barbearia = barbeariaService.buscarDoDono(barbeariaId);
        LocalDate hoje = agenda.hoje();
        YearMonth mes = YearMonth.from(hoje);
        long hojeTotal = agendamentos.count(todos(daBarbearia(barbeariaId), aPartirDe(hoje), ate(hoje), naoCancelado()));
        return new DashboardProprietarioResponse(barbearia.getId(), barbearia.getNome(),
                barbeiros.countByBarbeariaIdAndAtivoTrue(barbeariaId), servicos.countByBarbeariaIdAndAtivoTrue(barbeariaId),
                hojeTotal, agenda.contarFuturosDaBarbearia(barbeariaId),
                noMes(barbeariaId, StatusAgendamento.COMPLETED, mes), noMes(barbeariaId, StatusAgendamento.CANCELLED, mes),
                noMes(barbeariaId, StatusAgendamento.NO_SHOW, mes));
    }

    public EstatisticasAdminResponse estatisticasAdmin() {
        Map<Role, long[]> porPerfil = new EnumMap<>(Role.class);
        Arrays.stream(Role.values()).forEach(r -> porPerfil.put(r, new long[2]));
        for (Object[] linha : usuarios.contarPorRoleEAtivo()) {
            porPerfil.get((Role) linha[0])[Boolean.TRUE.equals(linha[1]) ? 0 : 1] = (Long) linha[2];
        }
        List<EstatisticasAdminResponse.UsuariosPorPerfil> usuariosPorPerfil = porPerfil.entrySet().stream()
                .map(e -> new EstatisticasAdminResponse.UsuariosPorPerfil(e.getKey(), e.getValue()[0], e.getValue()[1]))
                .toList();

        Map<StatusBarbearia, Long> barbeariasPorStatus = zerado(StatusBarbearia.class);
        barbearias.contarPorStatus().forEach(l -> barbeariasPorStatus.put((StatusBarbearia) l[0], (Long) l[1]));

        YearMonth mes = YearMonth.from(agenda.hoje());
        Map<StatusAgendamento, Long> noMes = zerado(StatusAgendamento.class);
        agendamentos.contarPorStatusNoPeriodo(mes.atDay(1), mes.atEndOfMonth())
                .forEach(l -> noMes.put((StatusAgendamento) l[0], (Long) l[1]));
        Map<StatusAgendamento, Long> total = zerado(StatusAgendamento.class);
        agendamentos.contarPorStatus().forEach(l -> total.put((StatusAgendamento) l[0], (Long) l[1]));

        return new EstatisticasAdminResponse(usuariosPorPerfil, barbeariasPorStatus, noMes, total);
    }

    private long noMes(Long barbeariaId, StatusAgendamento status, YearMonth mes) {
        return agendamentos.count(todos(daBarbearia(barbeariaId), comStatus(status), aPartirDe(mes.atDay(1)),
                ate(mes.atEndOfMonth())));
    }

    private static <E extends Enum<E>> Map<E, Long> zerado(Class<E> tipo) {
        Map<E, Long> mapa = new EnumMap<>(tipo);
        for (E valor : tipo.getEnumConstants()) {
            mapa.put(valor, 0L);
        }
        return mapa;
    }
}
