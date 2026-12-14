package com.barberconnect.service;

import com.barberconnect.config.AgendaProperties;
import com.barberconnect.dto.agendamento.AgendamentoRequest;
import com.barberconnect.dto.agendamento.AgendamentoResponse;
import com.barberconnect.dto.agendamento.AgendamentoResponse.Acoes;
import com.barberconnect.dto.agendamento.CancelamentoRequest;
import com.barberconnect.dto.agendamento.ReagendamentoRequest;
import com.barberconnect.dto.agendamento.StatusAtendimentoRequest;
import com.barberconnect.dto.comum.PageResponse;
import com.barberconnect.event.BarbeariaSuspensaEvent;
import com.barberconnect.event.UsuarioDesativadoEvent;
import com.barberconnect.exception.AcessoNegadoException;
import com.barberconnect.exception.ApiException;
import com.barberconnect.exception.ConflitoException;
import com.barberconnect.exception.RecursoNaoEncontradoException;
import com.barberconnect.exception.RegraNegocioException;
import com.barberconnect.exception.RequisicaoInvalidaException;
import com.barberconnect.mapper.AgendamentoMapper;
import com.barberconnect.model.Agendamento;
import com.barberconnect.model.Barbeiro;
import com.barberconnect.model.CanceladoPor;
import com.barberconnect.model.Role;
import com.barberconnect.model.Servico;
import com.barberconnect.model.StatusAgendamento;
import com.barberconnect.model.StatusBarbearia;
import com.barberconnect.model.Usuario;
import com.barberconnect.repository.AgendamentoRepository;
import com.barberconnect.security.UsuarioAutenticado;
import com.barberconnect.service.CalculadoraDeHorarios.Motivo;
import com.barberconnect.validation.Normalizacao;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Agendamentos (RF13–RF17, RN24–RN35): reserva sem condição de corrida, reagendamento, cancelamento,
 * conclusão/falta e o cancelamento automático quando o ADMIN desativa um usuário ou suspende uma barbearia.
 */
@Service
@Transactional
public class AgendamentoService {

    public enum Periodo { FUTUROS, HISTORICO }

    /** Filtros da listagem; o escopo (de quem são os agendamentos) vem sempre do perfil autenticado. */
    public record Filtro(Periodo periodo, LocalDate dataInicio, LocalDate dataFim, StatusAgendamento status,
                         Long barbeariaId, Long barbeiroId) {
    }

    private static final Set<String> ORDENACOES = Set.of("data", "horarioInicio", "status", "dataCriacao");

    private final AgendamentoRepository agendamentos;
    private final DisponibilidadeService disponibilidade;
    private final BarbeiroService barbeiroService;
    private final UsuarioService usuarioService;
    private final AutorizacaoService autorizacao;
    private final AgendaConsultaService agenda;
    private final AgendaProperties propriedades;
    private final Clock clock;

    public AgendamentoService(AgendamentoRepository agendamentos, DisponibilidadeService disponibilidade,
                              BarbeiroService barbeiroService, UsuarioService usuarioService,
                              AutorizacaoService autorizacao, AgendaConsultaService agenda,
                              AgendaProperties propriedades, Clock clock) {
        this.agendamentos = agendamentos;
        this.disponibilidade = disponibilidade;
        this.barbeiroService = barbeiroService;
        this.usuarioService = usuarioService;
        this.autorizacao = autorizacao;
        this.agenda = agenda;
        this.propriedades = propriedades;
        this.clock = clock;
    }

    // ------------------------------------------------------------------ consultas

    @Transactional(readOnly = true)
    public PageResponse<AgendamentoResponse> listar(Filtro filtro, Pageable pageable) {
        UsuarioAutenticado eu = autorizacao.usuario();
        Sort padrao = filtro.periodo() == Periodo.HISTORICO
                ? Sort.by(Sort.Direction.DESC, "data", "horarioInicio")
                : Sort.by("data", "horarioInicio");
        Pageable pagina = Paginacao.validar(pageable, ORDENACOES, padrao);
        LocalDateTime agora = agenda.agora();
        Specification<Agendamento> periodo = filtro.periodo() == null ? null
                : filtro.periodo() == Periodo.FUTUROS
                    ? AgendamentoSpecs.futuros(agora.toLocalDate(), agora.toLocalTime())
                    : AgendamentoSpecs.historico(agora.toLocalDate(), agora.toLocalTime());
        Specification<Agendamento> spec = AgendamentoSpecs.todos(escopo(eu), periodo,
                AgendamentoSpecs.aPartirDe(filtro.dataInicio()), AgendamentoSpecs.ate(filtro.dataFim()),
                AgendamentoSpecs.comStatus(filtro.status()), AgendamentoSpecs.daBarbearia(filtro.barbeariaId()),
                AgendamentoSpecs.doBarbeiro(filtro.barbeiroId()));
        Page<Agendamento> resultado = agendamentos.findAll(spec, pagina);
        return PageResponse.de(resultado, a -> paraResposta(a, eu, agora));
    }

    @Transactional(readOnly = true)
    public AgendamentoResponse detalhar(Long id) {
        Agendamento agendamento = buscar(id);
        UsuarioAutenticado eu = autorizacao.usuario();
        if (relacao(agendamento, eu) == null) {
            throw new AcessoNegadoException("Você não tem acesso a este agendamento.");
        }
        return paraResposta(agendamento, eu, agenda.agora());
    }

    /** Usado pelos dashboards: mesma resposta (com as ações permitidas) da listagem. */
    @Transactional(readOnly = true)
    public List<AgendamentoResponse> paraResposta(List<Agendamento> lista) {
        UsuarioAutenticado eu = autorizacao.usuario();
        LocalDateTime agora = agenda.agora();
        return lista.stream().map(a -> paraResposta(a, eu, agora)).toList();
    }

    // ------------------------------------------------------------------ reserva (RN27, arquitetura §8.2)

    /**
     * 1) trava a linha do barbeiro (primeira instrução), 2) trava a linha do cliente (RN31), 3) revalida
     * tudo com a CalculadoraDeHorarios, 4) grava; a UNIQUE uk_agend_slot é a última barreira.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AgendamentoResponse criar(AgendamentoRequest r) {
        UsuarioAutenticado eu = autorizacao.usuario();
        if (!eu.is(Role.CLIENTE)) {
            throw new AcessoNegadoException("Apenas clientes podem fazer agendamentos.");
        }
        Barbeiro barbeiro = barbeiroService.bloquearParaAgenda(r.barbeiroId());
        Usuario cliente = usuarioService.bloquearParaAtualizacao(eu.id());
        validarBarbeiroAgendavel(barbeiro, r.barbeariaId());
        Servico servico = disponibilidade.servicoDoBarbeiro(barbeiro, r.servicoId());

        long futuros = agenda.contarFuturosDoCliente(cliente.getId());
        if (futuros >= propriedades.maxFuturosPorCliente()) {
            throw new RegraNegocioException("Você já tem " + futuros + " agendamentos futuros, o limite permitido. "
                    + "Cancele um deles ou aguarde o atendimento para agendar outro.")
                    .com("codigo", "LIMITE_AGENDAMENTOS");
        }
        validarHorario(barbeiro, cliente.getId(), servico.getDuracaoMinutos(), r.data(), r.horarioInicio(), null);

        Agendamento agendamento = new Agendamento(cliente, barbeiro, servico, r.data(), r.horarioInicio(),
                Normalizacao.texto(r.observacao()));
        agendamentos.saveAndFlush(agendamento);
        return paraResposta(agendamento, eu, agenda.agora());
    }

    /** RN34: mesma regra da criação, mesmo barbeiro e serviço, mantendo o snapshot de preço e duração. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AgendamentoResponse reagendar(Long id, ReagendamentoRequest r) {
        Agendamento agendamento = buscar(id);
        UsuarioAutenticado eu = autorizacao.usuario();
        CanceladoPor relacao = relacao(agendamento, eu);
        if (relacao != CanceladoPor.CLIENTE && relacao != CanceladoPor.PROPRIETARIO) {
            throw new AcessoNegadoException("Apenas o cliente ou o proprietário da barbearia podem reagendar.");
        }
        exigirAberto(agendamento);
        LocalDateTime agora = agenda.agora();
        if (relacao == CanceladoPor.CLIENTE && !dentroDoPrazoDoCliente(agendamento, agora)) {
            throw prazoExpirado("O reagendamento");
        }
        if (relacao == CanceladoPor.PROPRIETARIO && !agora.isBefore(agendamento.getInicio())) {
            throw new RegraNegocioException("Este atendimento já começou e não pode ser reagendado.")
                    .com("codigo", "ATENDIMENTO_INICIADO");
        }

        Barbeiro barbeiro = barbeiroService.bloquearParaAgenda(agendamento.getBarbeiro().getId());
        usuarioService.bloquearParaAtualizacao(agendamento.getCliente().getId());
        validarBarbeiroAgendavel(barbeiro, agendamento.getBarbearia().getId());
        disponibilidade.servicoDoBarbeiro(barbeiro, agendamento.getServico().getId());
        validarHorario(barbeiro, agendamento.getCliente().getId(), agendamento.getDuracaoRegistrada(), r.data(),
                r.horarioInicio(), agendamento.getId());

        agendamento.remarcar(r.data(), r.horarioInicio());
        if (r.observacao() != null) {
            agendamento.setObservacao(Normalizacao.texto(r.observacao()));
        }
        agendamentos.saveAndFlush(agendamento);
        return paraResposta(agendamento, eu, agenda.agora());
    }

    /** RN32/RN33: prazos e motivo conforme quem cancela. Concorrência resolvida pelo @Version (RN35). */
    public AgendamentoResponse cancelar(Long id, CancelamentoRequest r) {
        Agendamento agendamento = buscar(id);
        UsuarioAutenticado eu = autorizacao.usuario();
        CanceladoPor relacao = relacao(agendamento, eu);
        if (relacao == null) {
            throw new AcessoNegadoException("Você não tem acesso a este agendamento.");
        }
        exigirAberto(agendamento);
        LocalDateTime agora = agenda.agora();
        String motivo = Normalizacao.texto(r == null ? null : r.motivo());
        switch (relacao) {
            case CLIENTE -> {
                if (!dentroDoPrazoDoCliente(agendamento, agora)) {
                    throw prazoExpirado("O cancelamento");
                }
            }
            case BARBEIRO, PROPRIETARIO -> {
                if (!agora.isBefore(agendamento.getInicio())) {
                    throw new RegraNegocioException("Este atendimento já começou. Registre a conclusão ou a falta do cliente.")
                            .com("codigo", "ATENDIMENTO_INICIADO");
                }
                exigirMotivo(motivo);
            }
            default -> exigirMotivo(motivo);
        }
        agendamento.cancelar(relacao, motivo, clock.instant());
        agendamentos.saveAndFlush(agendamento);
        return paraResposta(agendamento, eu, agora);
    }

    /** CONFIRMED → COMPLETED ou NO_SHOW, somente após o início, pelo barbeiro do atendimento ou pelo dono. */
    public AgendamentoResponse atualizarStatus(Long id, StatusAtendimentoRequest r) {
        if (r.status() != StatusAgendamento.COMPLETED && r.status() != StatusAgendamento.NO_SHOW) {
            throw RequisicaoInvalidaException.campo("status", "deve ser COMPLETED ou NO_SHOW");
        }
        Agendamento agendamento = buscar(id);
        UsuarioAutenticado eu = autorizacao.usuario();
        CanceladoPor relacao = relacao(agendamento, eu);
        if (relacao != CanceladoPor.BARBEIRO && relacao != CanceladoPor.PROPRIETARIO) {
            throw new AcessoNegadoException("Apenas o barbeiro do atendimento ou o proprietário podem atualizar o status.");
        }
        exigirAberto(agendamento);
        if (agendamento.getStatus() != StatusAgendamento.CONFIRMED) {
            throw new RegraNegocioException("O agendamento ainda não foi confirmado.").com("codigo", "NAO_CONFIRMADO");
        }
        LocalDateTime agora = agenda.agora();
        if (agora.isBefore(agendamento.getInicio())) {
            throw new RegraNegocioException("O status só pode ser atualizado depois do horário de início.")
                    .com("codigo", "ANTES_DO_INICIO");
        }
        agendamento.setStatus(r.status());
        agendamentos.saveAndFlush(agendamento);
        return paraResposta(agendamento, eu, agora);
    }

    // ------------------------------------------------------------------ efeitos das desativações (§3.6)

    @EventListener
    public void aoDesativarUsuario(UsuarioDesativadoEvent evento) {
        LocalDateTime agora = agenda.agora();
        List<Agendamento> futuros = new ArrayList<>(agendamentos.futurosDoCliente(evento.usuarioId(),
                AgendaConsultaService.ABERTOS, agora.toLocalDate(), agora.toLocalTime()));
        futuros.addAll(agendamentos.futurosDoUsuarioBarbeiro(evento.usuarioId(), AgendaConsultaService.ABERTOS,
                agora.toLocalDate(), agora.toLocalTime()));
        cancelarPeloSistema(futuros, "Conta desativada pela administração.");
    }

    @EventListener
    public void aoSuspenderBarbearia(BarbeariaSuspensaEvent evento) {
        cancelarPeloSistema(agenda.futurosDaBarbearia(evento.barbeariaId()), "Estabelecimento suspenso.");
    }

    private void cancelarPeloSistema(List<Agendamento> futuros, String motivo) {
        futuros.stream().distinct().forEach(a -> a.cancelar(CanceladoPor.SISTEMA, motivo, clock.instant()));
        agendamentos.flush();
    }

    // ------------------------------------------------------------------ regras

    private Agendamento buscar(Long id) {
        return agendamentos.findDetalhado(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Agendamento não encontrado."));
    }

    /** Escopo automático por perfil (arquitetura.md §6.8). */
    private static Specification<Agendamento> escopo(UsuarioAutenticado eu) {
        return switch (eu.role()) {
            case CLIENTE -> AgendamentoSpecs.doCliente(eu.id());
            case BARBEIRO -> AgendamentoSpecs.doUsuarioBarbeiro(eu.id());
            case PROPRIETARIO -> AgendamentoSpecs.doProprietario(eu.id());
            case ADMIN -> null;
        };
    }

    /** Papel do usuário NESTE agendamento; nulo se não participa. */
    static CanceladoPor relacao(Agendamento a, UsuarioAutenticado eu) {
        if (eu.is(Role.ADMIN)) {
            return CanceladoPor.ADMIN;
        }
        if (a.getBarbearia().pertenceA(eu.id())) {
            return CanceladoPor.PROPRIETARIO;
        }
        if (a.getBarbeiro().getUsuario().getId().equals(eu.id())) {
            return CanceladoPor.BARBEIRO;
        }
        if (a.getCliente().getId().equals(eu.id())) {
            return CanceladoPor.CLIENTE;
        }
        return null;
    }

    private AgendamentoResponse paraResposta(Agendamento a, UsuarioAutenticado eu, LocalDateTime agora) {
        return AgendamentoMapper.toResponse(a, acoes(a, eu, agora));
    }

    /** O que o usuário pode fazer agora (o frontend apenas reflete; o backend revalida tudo). */
    Acoes acoes(Agendamento a, UsuarioAutenticado eu, LocalDateTime agora) {
        CanceladoPor relacao = relacao(a, eu);
        if (relacao == null) {
            return new Acoes(false, false, false);
        }
        boolean aberto = a.getStatus().isAberto();
        boolean antesDoInicio = agora.isBefore(a.getInicio());
        boolean noPrazo = dentroDoPrazoDoCliente(a, agora);
        boolean podeCancelar = aberto && switch (relacao) {
            case ADMIN -> true;
            case CLIENTE -> noPrazo;
            default -> antesDoInicio;
        };
        boolean podeReagendar = aberto && ((relacao == CanceladoPor.CLIENTE && noPrazo)
                || (relacao == CanceladoPor.PROPRIETARIO && antesDoInicio));
        boolean podeAtualizarStatus = a.getStatus() == StatusAgendamento.CONFIRMED && !antesDoInicio
                && (relacao == CanceladoPor.BARBEIRO || relacao == CanceladoPor.PROPRIETARIO);
        return new Acoes(podeCancelar, podeReagendar, podeAtualizarStatus);
    }

    private boolean dentroDoPrazoDoCliente(Agendamento a, LocalDateTime agora) {
        return !agora.isAfter(a.getInicio().minusHours(propriedades.prazoCancelamentoHoras()));
    }

    private ApiException prazoExpirado(String acao) {
        return new RegraNegocioException(acao + " só pode ser feito até " + propriedades.prazoCancelamentoHoras()
                + " horas antes do horário marcado. Entre em contato com a barbearia.")
                .com("codigo", "PRAZO_EXPIRADO");
    }

    private static void exigirAberto(Agendamento a) {
        if (!a.getStatus().isAberto()) {
            throw new ConflitoException("Este agendamento já foi encerrado (" + a.getStatus() + ") e não pode ser alterado.")
                    .com("codigo", "ESTADO_FINAL");
        }
    }

    private static void exigirMotivo(String motivo) {
        if (motivo == null) {
            throw RequisicaoInvalidaException.campo("motivo", "informe o motivo do cancelamento");
        }
    }

    private static void validarBarbeiroAgendavel(Barbeiro barbeiro, Long barbeariaId) {
        if (!barbeiro.getBarbearia().getId().equals(barbeariaId)) {
            throw new RegraNegocioException("O barbeiro escolhido não atende nesta barbearia.")
                    .com("codigo", "BARBEIRO_DE_OUTRA_BARBEARIA");
        }
        if (barbeiro.getBarbearia().getStatus() != StatusBarbearia.ATIVA) {
            throw new RegraNegocioException("Esta barbearia não está recebendo agendamentos no momento.")
                    .com("codigo", "BARBEARIA_INDISPONIVEL");
        }
        if (!barbeiro.isAtende()) {
            throw new RegraNegocioException("Este barbeiro não está recebendo agendamentos no momento.")
                    .com("codigo", "BARBEIRO_INDISPONIVEL");
        }
    }

    /** RN25 (via CalculadoraDeHorarios) + RN31 (o cliente não pode ter dois horários sobrepostos). */
    private void validarHorario(Barbeiro barbeiro, Long clienteId, int duracao, LocalDate data, LocalTime inicio,
                                Long ignorarAgendamentoId) {
        Optional<Motivo> motivo = disponibilidade.validarHorario(barbeiro, duracao, data, inicio, ignorarAgendamentoId);
        if (motivo.isPresent()) {
            Motivo m = motivo.get();
            if (m == Motivo.OCUPADO) {
                throw new ConflitoException(m.mensagem()).com("codigo", m.name());
            }
            throw new RegraNegocioException(m.mensagem()).com("codigo", m.name());
        }
        LocalTime fim = inicio.plusMinutes(duracao);
        boolean sobrepoe = agenda.ocupandoAgendaDoClienteNaData(clienteId, data).stream()
                .filter(a -> !a.getId().equals(ignorarAgendamentoId))
                .anyMatch(a -> a.getHorarioInicio().isBefore(fim) && inicio.isBefore(a.getHorarioFim()));
        if (sobrepoe) {
            throw new RegraNegocioException("Você já tem um agendamento que coincide com este horário.")
                    .com("codigo", "CONFLITO_CLIENTE");
        }
    }
}
