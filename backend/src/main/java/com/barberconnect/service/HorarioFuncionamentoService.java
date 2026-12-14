package com.barberconnect.service;

import com.barberconnect.dto.horario.HorarioRequest;
import com.barberconnect.dto.horario.HorarioResponse;
import com.barberconnect.exception.ConflitoException;
import com.barberconnect.exception.RecursoNaoEncontradoException;
import com.barberconnect.exception.RequisicaoInvalidaException;
import com.barberconnect.mapper.HorarioMapper;
import com.barberconnect.model.Agendamento;
import com.barberconnect.model.Barbearia;
import com.barberconnect.model.HorarioFuncionamento;
import com.barberconnect.repository.HorarioFuncionamentoRepository;
import java.util.Collection;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Expediente semanal (RF26, RN19, RN20). */
@Service
@Transactional
public class HorarioFuncionamentoService {

    private final HorarioFuncionamentoRepository horarios;
    private final BarbeariaService barbeariaService;
    private final AutorizacaoService autorizacao;
    private final AgendaConsultaService agenda;

    public HorarioFuncionamentoService(HorarioFuncionamentoRepository horarios, BarbeariaService barbeariaService,
                                       AutorizacaoService autorizacao, AgendaConsultaService agenda) {
        this.horarios = horarios;
        this.barbeariaService = barbeariaService;
        this.autorizacao = autorizacao;
        this.agenda = agenda;
    }

    @Transactional(readOnly = true)
    public List<HorarioFuncionamento> daBarbearia(Long barbeariaId) {
        return horarios.findByBarbeariaIdOrderByDiaSemanaAsc(barbeariaId);
    }

    @Transactional(readOnly = true)
    public List<HorarioFuncionamento> dasBarbearias(Collection<Long> barbeariaIds) {
        return barbeariaIds.isEmpty() ? List.of() : horarios.findByBarbeariaIdInOrderByDiaSemanaAsc(barbeariaIds);
    }

    @Transactional(readOnly = true)
    public List<HorarioResponse> listar(Long barbeariaId) {
        barbeariaService.buscarVisivel(barbeariaId);
        return daBarbearia(barbeariaId).stream().map(HorarioMapper::toResponse).toList();
    }

    public HorarioResponse criar(HorarioRequest r) {
        if (r.barbeariaId() == null) {
            throw RequisicaoInvalidaException.campo("barbeariaId", "não deve ser nulo");
        }
        if (r.diaSemana() == null) {
            throw RequisicaoInvalidaException.campo("diaSemana", "não deve ser nulo");
        }
        Barbearia barbearia = barbeariaService.buscarDoDono(r.barbeariaId());
        if (horarios.existsByBarbeariaIdAndDiaSemana(barbearia.getId(), r.diaSemana())) {
            throw new ConflitoException("Já existe horário de funcionamento para este dia da semana.");
        }
        HorarioFuncionamento horario = new HorarioFuncionamento(barbearia, r.diaSemana());
        aplicar(horario, r);
        if (r.ativo() != null) {
            horario.setAtivo(r.ativo());
        }
        return HorarioMapper.toResponse(horarios.saveAndFlush(horario));
    }

    /** RN20: recusa (409) se a mudança deixar agendamentos futuros fora do novo expediente. */
    public HorarioResponse atualizar(Long id, HorarioRequest r) {
        HorarioFuncionamento horario = horarios.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Horário de funcionamento não encontrado."));
        autorizacao.garantirDono(horario.getBarbearia());
        boolean ativo = r.ativo() == null ? horario.isAtivo() : r.ativo();
        long afetados = agenda.futurosDaBarbearia(horario.getBarbearia().getId()).stream()
                .filter(a -> a.getData().getDayOfWeek().getValue() == horario.getDiaSemana())
                .filter(a -> !ativo || !cabeNoExpediente(a, r))
                .count();
        if (afetados > 0) {
            throw new ConflitoException("A alteração deixaria " + afetados
                    + " agendamento(s) futuro(s) fora do expediente. Reagende ou cancele-os antes.")
                    .com("quantidade", afetados);
        }
        aplicar(horario, r);
        horario.setAtivo(ativo);
        return HorarioMapper.toResponse(horarios.saveAndFlush(horario));
    }

    private static boolean cabeNoExpediente(Agendamento a, HorarioRequest r) {
        boolean dentro = !a.getHorarioInicio().isBefore(r.horaAbertura()) && !a.getHorarioFim().isAfter(r.horaFechamento());
        boolean noIntervalo = r.intervaloInicio() != null
                && a.getHorarioInicio().isBefore(r.intervaloFim()) && r.intervaloInicio().isBefore(a.getHorarioFim());
        return dentro && !noIntervalo;
    }

    private static void aplicar(HorarioFuncionamento h, HorarioRequest r) {
        h.setHoraAbertura(r.horaAbertura());
        h.setHoraFechamento(r.horaFechamento());
        h.setIntervaloInicio(r.intervaloInicio());
        h.setIntervaloFim(r.intervaloFim());
    }
}
