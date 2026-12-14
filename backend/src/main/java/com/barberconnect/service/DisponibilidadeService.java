package com.barberconnect.service;

import com.barberconnect.config.AgendaProperties;
import com.barberconnect.dto.disponibilidade.AgendaDiaResponse;
import com.barberconnect.dto.disponibilidade.AgendaDiaResponse.Atendimento;
import com.barberconnect.dto.disponibilidade.AgendaDiaResponse.Segmento;
import com.barberconnect.dto.disponibilidade.AgendaDiaResponse.TipoSegmento;
import com.barberconnect.dto.disponibilidade.BloqueioRequest;
import com.barberconnect.dto.disponibilidade.BloqueioResponse;
import com.barberconnect.dto.disponibilidade.DiasDisponiveisResponse;
import com.barberconnect.dto.disponibilidade.HorariosLivresResponse;
import com.barberconnect.exception.ConflitoException;
import com.barberconnect.exception.RecursoNaoEncontradoException;
import com.barberconnect.exception.RegraNegocioException;
import com.barberconnect.exception.RequisicaoInvalidaException;
import com.barberconnect.mapper.DisponibilidadeMapper;
import com.barberconnect.model.Agendamento;
import com.barberconnect.model.Barbeiro;
import com.barberconnect.model.Disponibilidade;
import com.barberconnect.model.HorarioFuncionamento;
import com.barberconnect.model.Servico;
import com.barberconnect.model.TipoDisponibilidade;
import com.barberconnect.model.Usuario;
import com.barberconnect.repository.DisponibilidadeRepository;
import com.barberconnect.service.CalculadoraDeHorarios.Dia;
import com.barberconnect.service.CalculadoraDeHorarios.Expediente;
import com.barberconnect.service.CalculadoraDeHorarios.Faixa;
import com.barberconnect.service.CalculadoraDeHorarios.Motivo;
import com.barberconnect.validation.Normalizacao;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Disponibilidade do barbeiro: horários livres, dias do mês com vaga, linha do tempo do dia e
 * bloqueios/folgas (RF11, RF18, RF19, RN21–RN25). Monta o dia e delega a decisão à CalculadoraDeHorarios.
 */
@Service
@Transactional(readOnly = true)
public class DisponibilidadeService {

    static final int MAX_DIAS_BLOQUEIO = 31;
    static final int MAX_DIAS_CONSULTA = 93;

    private final DisponibilidadeRepository disponibilidades;
    private final HorarioFuncionamentoService horarioService;
    private final BarbeiroService barbeiroService;
    private final ServicoService servicoService;
    private final UsuarioService usuarioService;
    private final AutorizacaoService autorizacao;
    private final AgendaConsultaService agenda;
    private final CalculadoraDeHorarios calculadora;
    private final int horizonteDias;

    public DisponibilidadeService(DisponibilidadeRepository disponibilidades, HorarioFuncionamentoService horarioService,
                                  BarbeiroService barbeiroService, ServicoService servicoService,
                                  UsuarioService usuarioService, AutorizacaoService autorizacao,
                                  AgendaConsultaService agenda, AgendaProperties propriedades) {
        this.disponibilidades = disponibilidades;
        this.horarioService = horarioService;
        this.barbeiroService = barbeiroService;
        this.servicoService = servicoService;
        this.usuarioService = usuarioService;
        this.autorizacao = autorizacao;
        this.agenda = agenda;
        this.calculadora = new CalculadoraDeHorarios(propriedades.passoMinutos(),
                propriedades.antecedenciaMinimaMinutos(), propriedades.horizonteDias());
        this.horizonteDias = propriedades.horizonteDias();
    }

    // ------------------------------------------------------------------ motor (usado na reserva)

    /** Revalida um horário (RN27). {@code ignorarAgendamentoId} exclui o próprio agendamento no reagendamento. */
    public Optional<Motivo> validarHorario(Barbeiro barbeiro, int duracaoMinutos, LocalDate data, LocalTime inicio,
                                           Long ignorarAgendamentoId) {
        Dia dia = montarDias(barbeiro, data, data, ignorarAgendamentoId).get(data);
        return calculadora.validar(dia, duracaoMinutos, inicio, agenda.agora());
    }

    /** RN25.8: serviço ativo, da mesma barbearia e associado ao barbeiro. */
    public Servico servicoDoBarbeiro(Barbeiro barbeiro, Long servicoId) {
        Servico servico = servicoService.buscarEntidade(servicoId);
        if (!servico.isAtivo() || !servico.getBarbearia().getId().equals(barbeiro.getBarbearia().getId())
                || !barbeiro.executa(servico)) {
            throw new RegraNegocioException("Este serviço não está disponível com o barbeiro escolhido.")
                    .com("codigo", "SERVICO_INDISPONIVEL");
        }
        return servico;
    }

    // ------------------------------------------------------------------ consultas públicas

    public HorariosLivresResponse horariosLivres(Long barbeiroId, Long servicoId, LocalDate data) {
        Barbeiro barbeiro = barbeiroService.buscarAtendendo(barbeiroId);
        Servico servico = servicoDoBarbeiro(barbeiro, servicoId);
        Dia dia = montarDias(barbeiro, data, data, null).get(data);
        List<LocalTime> horarios = calculadora.horariosLivres(dia, servico.getDuracaoMinutos(), agenda.agora());
        return new HorariosLivresResponse(data, barbeiroId, servicoId, servico.getDuracaoMinutos(), servico.getPreco(),
                horarios);
    }

    /** Dias do mês com pelo menos um horário livre: as mesmas três consultas cobrem o mês inteiro. */
    public DiasDisponiveisResponse diasDisponiveis(Long barbeiroId, Long servicoId, YearMonth mes) {
        Barbeiro barbeiro = barbeiroService.buscarAtendendo(barbeiroId);
        Servico servico = servicoDoBarbeiro(barbeiro, servicoId);
        LocalDateTime agora = agenda.agora();
        LocalDate hoje = agora.toLocalDate();
        LocalDate inicio = mes.atDay(1).isBefore(hoje) ? hoje : mes.atDay(1);
        LocalDate limite = hoje.plusDays(horizonteDias);
        LocalDate fim = mes.atEndOfMonth().isAfter(limite) ? limite : mes.atEndOfMonth();
        List<LocalDate> dias = new ArrayList<>();
        if (!inicio.isAfter(fim)) {
            for (Dia dia : montarDias(barbeiro, inicio, fim, null).values()) {
                if (!calculadora.horariosLivres(dia, servico.getDuracaoMinutos(), agora).isEmpty()) {
                    dias.add(dia.data());
                }
            }
        }
        return new DiasDisponiveisResponse(mes.toString(), barbeiroId, servicoId, dias);
    }

    // ------------------------------------------------------------------ gestão da agenda (próprio barbeiro ou dono)

    /** Linha do tempo do dia: LIVRE, OCUPADO, BLOQUEADO e INTERVALO (RF18). */
    public AgendaDiaResponse agendaDia(Long barbeiroId, LocalDate data) {
        Barbeiro barbeiro = barbeiroService.buscarEntidade(barbeiroId);
        autorizacao.garantirGestaoDaAgenda(barbeiro);
        HorarioFuncionamento horario = expedienteDaSemana(barbeiro).get(data.getDayOfWeek().getValue());
        List<Disponibilidade> indisponiveis = disponibilidades.doPeriodo(barbeiroId, data, data);
        List<Agendamento> ocupados = agenda.ocupandoAgendaDoBarbeiro(barbeiroId, data, data);
        Disponibilidade folga = indisponiveis.stream()
                .filter(d -> d.getTipo() == TipoDisponibilidade.FOLGA).findFirst().orElse(null);
        List<Disponibilidade> bloqueios = indisponiveis.stream()
                .filter(d -> d.getTipo() == TipoDisponibilidade.BLOQUEIO).toList();
        List<Segmento> segmentos = linhaDoTempo(horario, folga, bloqueios, ocupados);
        return new AgendaDiaResponse(data, barbeiroId, horario == null, folga != null,
                horario == null ? null : horario.getHoraAbertura(), horario == null ? null : horario.getHoraFechamento(),
                segmentos);
    }

    public List<BloqueioResponse> listarBloqueios(Long barbeiroId, LocalDate inicio, LocalDate fim) {
        Barbeiro barbeiro = barbeiroService.buscarEntidade(barbeiroId);
        autorizacao.garantirGestaoDaAgenda(barbeiro);
        LocalDate de = inicio == null ? agenda.hoje() : inicio;
        LocalDate ate = fim == null ? de.plusDays(horizonteDias) : fim;
        if (ate.isBefore(de)) {
            throw RequisicaoInvalidaException.campo("dataFim", "deve ser igual ou posterior à data inicial");
        }
        if (ChronoUnit.DAYS.between(de, ate) >= MAX_DIAS_CONSULTA) {
            throw RequisicaoInvalidaException.campo("dataFim", "o período pode ter no máximo " + MAX_DIAS_CONSULTA + " dias");
        }
        return disponibilidades.doPeriodo(barbeiroId, de, ate).stream().map(DisponibilidadeMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<BloqueioResponse> futurosDoUsuarioBarbeiro(Long usuarioId) {
        return disponibilidades.futurasDoUsuarioBarbeiro(usuarioId, agenda.hoje()).stream()
                .map(DisponibilidadeMapper::toResponse).toList();
    }

    /**
     * RN22: cria um registro por dia (até 31), sem passado e sem sobrepor agendamentos ativos (409 com a
     * lista). Trava a linha do barbeiro, como a reserva, para que ninguém agende no meio da operação.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public List<BloqueioResponse> criarBloqueios(BloqueioRequest r) {
        Barbeiro barbeiro = barbeiroService.buscarEntidade(r.barbeiroId());
        autorizacao.garantirGestaoDaAgenda(barbeiro);
        LocalDate fim = r.dataFim() == null ? r.data() : r.dataFim();
        validarPeriodo(r, fim);
        boolean folga = r.tipo() == TipoDisponibilidade.FOLGA;
        LocalDateTime agora = agenda.agora();
        if (r.data().isBefore(agora.toLocalDate())
                || (!folga && r.data().equals(agora.toLocalDate()) && !r.horaFim().isAfter(agora.toLocalTime()))) {
            throw new RegraNegocioException("Bloqueios e folgas não podem estar no passado.");
        }

        barbeiroService.bloquearParaAgenda(barbeiro.getId());

        List<Agendamento> conflitos = agenda.ocupandoAgendaDoBarbeiro(barbeiro.getId(), r.data(), fim).stream()
                .filter(a -> a.getStatus().isAberto())
                .filter(a -> LocalDateTime.of(a.getData(), a.getHorarioFim()).isAfter(agora))
                .filter(a -> folga || (a.getHorarioInicio().isBefore(r.horaFim()) && r.horaInicio().isBefore(a.getHorarioFim())))
                .toList();
        if (!conflitos.isEmpty()) {
            throw new ConflitoException("O período tem " + conflitos.size()
                    + " agendamento(s) ativo(s). Cancele-os antes de bloquear a agenda.")
                    .com("conflitos", conflitos.stream().map(DisponibilidadeService::resumoConflito).toList());
        }
        List<Disponibilidade> existentes = disponibilidades.doPeriodo(barbeiro.getId(), r.data(), fim);
        if (folga) {
            List<LocalDate> repetidas = existentes.stream()
                    .filter(d -> d.getTipo() == TipoDisponibilidade.FOLGA).map(Disponibilidade::getData).toList();
            if (!repetidas.isEmpty()) {
                throw new ConflitoException("Já existe folga cadastrada em parte deste período.").com("datas", repetidas);
            }
        }

        Usuario criador = usuarioService.buscarEntidade(autorizacao.usuario().id());
        String motivo = Normalizacao.texto(r.motivo());
        List<Disponibilidade> novos = new ArrayList<>();
        for (LocalDate dia = r.data(); !dia.isAfter(fim); dia = dia.plusDays(1)) {
            novos.add(new Disponibilidade(barbeiro, dia, r.tipo(), folga ? null : r.horaInicio(),
                    folga ? null : r.horaFim(), motivo, criador));
        }
        return disponibilidades.saveAllAndFlush(novos).stream().map(DisponibilidadeMapper::toResponse).toList();
    }

    /** Exclusão física: não há histórico a preservar. */
    @Transactional
    public void removerBloqueio(Long id) {
        Disponibilidade disponibilidade = disponibilidades.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Bloqueio não encontrado."));
        autorizacao.garantirGestaoDaAgenda(disponibilidade.getBarbeiro());
        disponibilidades.delete(disponibilidade);
    }

    // ------------------------------------------------------------------ montagem

    private Map<Integer, HorarioFuncionamento> expedienteDaSemana(Barbeiro barbeiro) {
        return horarioService.daBarbearia(barbeiro.getBarbearia().getId()).stream()
                .filter(HorarioFuncionamento::isAtivo)
                .collect(Collectors.toMap(HorarioFuncionamento::getDiaSemana, Function.identity()));
    }

    /** Três consultas (expediente, indisponibilidades e agendamentos) para todo o período. */
    private Map<LocalDate, Dia> montarDias(Barbeiro barbeiro, LocalDate inicio, LocalDate fim, Long ignorarAgendamentoId) {
        Map<Integer, HorarioFuncionamento> semana = expedienteDaSemana(barbeiro);
        List<Disponibilidade> indisponiveis = disponibilidades.doPeriodo(barbeiro.getId(), inicio, fim);
        List<Agendamento> ocupados = agenda.ocupandoAgendaDoBarbeiro(barbeiro.getId(), inicio, fim);
        Map<LocalDate, Dia> dias = new LinkedHashMap<>();
        for (LocalDate data = inicio; !data.isAfter(fim); data = data.plusDays(1)) {
            LocalDate dia = data;
            HorarioFuncionamento h = semana.get(dia.getDayOfWeek().getValue());
            Expediente expediente = h == null ? null
                    : new Expediente(h.getHoraAbertura(), h.getHoraFechamento(), h.getIntervaloInicio(), h.getIntervaloFim());
            boolean folga = indisponiveis.stream()
                    .anyMatch(d -> d.getData().equals(dia) && d.getTipo() == TipoDisponibilidade.FOLGA);
            List<Faixa> bloqueios = indisponiveis.stream()
                    .filter(d -> d.getData().equals(dia) && d.getTipo() == TipoDisponibilidade.BLOQUEIO)
                    .map(d -> new Faixa(d.getHoraInicio(), d.getHoraFim()))
                    .toList();
            List<Faixa> agendados = ocupados.stream()
                    .filter(a -> a.getData().equals(dia) && !a.getId().equals(ignorarAgendamentoId))
                    .map(a -> new Faixa(a.getHorarioInicio(), a.getHorarioFim()))
                    .toList();
            dias.put(dia, new Dia(dia, expediente, folga, bloqueios, agendados));
        }
        return dias;
    }

    /**
     * Divide o dia nos pontos de mudança (abertura, fechamento, intervalo, bloqueios e agendamentos) e
     * classifica cada trecho; trechos vizinhos iguais são unidos. Agendamentos fora do expediente (raros:
     * o expediente mudou depois) também aparecem, para que nada fique escondido.
     */
    static List<Segmento> linhaDoTempo(HorarioFuncionamento horario, Disponibilidade folga,
                                       List<Disponibilidade> bloqueios, List<Agendamento> ocupados) {
        TreeSet<LocalTime> pontos = new TreeSet<>();
        if (horario != null) {
            pontos.add(horario.getHoraAbertura());
            pontos.add(horario.getHoraFechamento());
            if (horario.getIntervaloInicio() != null) {
                pontos.add(horario.getIntervaloInicio());
                pontos.add(horario.getIntervaloFim());
            }
        }
        bloqueios.forEach(b -> { pontos.add(b.getHoraInicio()); pontos.add(b.getHoraFim()); });
        ocupados.forEach(a -> { pontos.add(a.getHorarioInicio()); pontos.add(a.getHorarioFim()); });

        List<Segmento> segmentos = new ArrayList<>();
        LocalTime anterior = null;
        for (LocalTime ponto : pontos) {
            if (anterior != null) {
                Segmento trecho = classificar(anterior, ponto, horario, folga, bloqueios, ocupados);
                if (trecho != null) {
                    unir(segmentos, trecho);
                }
            }
            anterior = ponto;
        }
        return segmentos;
    }

    private static Segmento classificar(LocalTime inicio, LocalTime fim, HorarioFuncionamento horario,
                                        Disponibilidade folga, List<Disponibilidade> bloqueios,
                                        List<Agendamento> ocupados) {
        for (Agendamento a : ocupados) {
            if (a.getHorarioInicio().isBefore(fim) && inicio.isBefore(a.getHorarioFim())) {
                return new Segmento(inicio, fim, TipoSegmento.OCUPADO,
                        new Atendimento(a.getId(), a.getCliente().getNome(), a.getCliente().getTelefone(),
                                a.getServico().getNome(), a.getStatus()), null);
            }
        }
        boolean noExpediente = horario != null && !inicio.isBefore(horario.getHoraAbertura())
                && !fim.isAfter(horario.getHoraFechamento());
        if (!noExpediente) {
            return null;
        }
        if (folga != null) {
            return new Segmento(inicio, fim, TipoSegmento.BLOQUEADO, null,
                    folga.getMotivo() == null ? "Folga" : folga.getMotivo());
        }
        for (Disponibilidade b : bloqueios) {
            if (b.getHoraInicio().isBefore(fim) && inicio.isBefore(b.getHoraFim())) {
                return new Segmento(inicio, fim, TipoSegmento.BLOQUEADO, null,
                        b.getMotivo() == null ? "Bloqueio" : b.getMotivo());
            }
        }
        if (horario.getIntervaloInicio() != null && horario.getIntervaloInicio().isBefore(fim)
                && inicio.isBefore(horario.getIntervaloFim())) {
            return new Segmento(inicio, fim, TipoSegmento.INTERVALO, null, null);
        }
        return new Segmento(inicio, fim, TipoSegmento.LIVRE, null, null);
    }

    private static void unir(List<Segmento> segmentos, Segmento trecho) {
        if (!segmentos.isEmpty()) {
            Segmento ultimo = segmentos.get(segmentos.size() - 1);
            boolean mesmoAtendimento = ultimo.atendimento() == null ? trecho.atendimento() == null
                    : trecho.atendimento() != null
                      && ultimo.atendimento().agendamentoId().equals(trecho.atendimento().agendamentoId());
            if (ultimo.fim().equals(trecho.inicio()) && ultimo.tipo() == trecho.tipo() && mesmoAtendimento
                    && Objects.equals(ultimo.motivo(), trecho.motivo())) {
                segmentos.set(segmentos.size() - 1,
                        new Segmento(ultimo.inicio(), trecho.fim(), ultimo.tipo(), ultimo.atendimento(), ultimo.motivo()));
                return;
            }
        }
        segmentos.add(trecho);
    }

    private static void validarPeriodo(BloqueioRequest r, LocalDate fim) {
        if (fim.isBefore(r.data())) {
            throw RequisicaoInvalidaException.campo("dataFim", "deve ser igual ou posterior à data");
        }
        if (ChronoUnit.DAYS.between(r.data(), fim) >= MAX_DIAS_BLOQUEIO) {
            throw RequisicaoInvalidaException.campo("dataFim", "o período pode ter no máximo " + MAX_DIAS_BLOQUEIO + " dias");
        }
        if (r.tipo() == TipoDisponibilidade.BLOQUEIO) {
            if (r.horaInicio() == null || r.horaFim() == null) {
                throw RequisicaoInvalidaException.campo(r.horaInicio() == null ? "horaInicio" : "horaFim",
                        "informe o horário do bloqueio");
            }
            if (!r.horaInicio().isBefore(r.horaFim())) {
                throw RequisicaoInvalidaException.campo("horaFim", "deve ser posterior ao horário de início");
            }
        } else if (r.horaInicio() != null || r.horaFim() != null) {
            throw RequisicaoInvalidaException.campo("horaInicio", "a folga ocupa o dia inteiro; não informe horários");
        }
    }

    private static Map<String, Object> resumoConflito(Agendamento a) {
        Map<String, Object> resumo = new LinkedHashMap<>();
        resumo.put("agendamentoId", a.getId());
        resumo.put("data", a.getData());
        resumo.put("horarioInicio", a.getHorarioInicio());
        resumo.put("horarioFim", a.getHorarioFim());
        resumo.put("cliente", a.getCliente().getNome());
        return resumo;
    }
}
