package com.barberconnect.service;

import com.barberconnect.model.Agendamento;
import com.barberconnect.model.StatusAgendamento;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.CriteriaBuilder;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.Objects;
import org.springframework.data.jpa.domain.Specification;

/** Filtros reutilizáveis de agendamentos (listagens, escopo por perfil e dashboards). */
final class AgendamentoSpecs {

    private AgendamentoSpecs() {
    }

    /** Combina com AND, ignorando filtros nulos. */
    @SafeVarargs
    static Specification<Agendamento> todos(Specification<Agendamento>... filtros) {
        return (raiz, consulta, cb) -> cb.and(Arrays.stream(filtros)
                .filter(Objects::nonNull)
                .map(f -> f.toPredicate(raiz, consulta, cb))
                .filter(Objects::nonNull)
                .toArray(Predicate[]::new));
    }

    static Specification<Agendamento> doCliente(Long usuarioId) {
        return (raiz, consulta, cb) -> cb.equal(raiz.get("cliente").get("id"), usuarioId);
    }

    static Specification<Agendamento> doUsuarioBarbeiro(Long usuarioId) {
        return (raiz, consulta, cb) -> cb.equal(raiz.get("barbeiro").get("usuario").get("id"), usuarioId);
    }

    static Specification<Agendamento> doProprietario(Long usuarioId) {
        return (raiz, consulta, cb) -> cb.equal(raiz.get("barbearia").get("proprietario").get("id"), usuarioId);
    }

    static Specification<Agendamento> daBarbearia(Long barbeariaId) {
        return barbeariaId == null ? null : (raiz, consulta, cb) -> cb.equal(raiz.get("barbearia").get("id"), barbeariaId);
    }

    static Specification<Agendamento> doBarbeiro(Long barbeiroId) {
        return barbeiroId == null ? null : (raiz, consulta, cb) -> cb.equal(raiz.get("barbeiro").get("id"), barbeiroId);
    }

    static Specification<Agendamento> comStatus(StatusAgendamento status) {
        return status == null ? null : (raiz, consulta, cb) -> cb.equal(raiz.get("status"), status);
    }

    static Specification<Agendamento> naoCancelado() {
        return (raiz, consulta, cb) -> cb.notEqual(raiz.get("status"), StatusAgendamento.CANCELLED);
    }

    static Specification<Agendamento> aPartirDe(LocalDate inicio) {
        return inicio == null ? null : (raiz, consulta, cb) -> cb.greaterThanOrEqualTo(raiz.<LocalDate>get("data"), inicio);
    }

    static Specification<Agendamento> ate(LocalDate fim) {
        return fim == null ? null : (raiz, consulta, cb) -> cb.lessThanOrEqualTo(raiz.<LocalDate>get("data"), fim);
    }

    /** Ainda vão acontecer: PENDING/CONFIRMED com início em ou depois de agora. */
    static Specification<Agendamento> futuros(LocalDate hoje, LocalTime hora) {
        return (raiz, consulta, cb) -> futuro(raiz, cb, hoje, hora);
    }

    /** Complemento de {@link #futuros}: já começaram ou foram encerrados. */
    static Specification<Agendamento> historico(LocalDate hoje, LocalTime hora) {
        return (raiz, consulta, cb) -> cb.not(futuro(raiz, cb, hoje, hora));
    }

    private static Predicate futuro(Root<Agendamento> raiz, CriteriaBuilder cb, LocalDate hoje, LocalTime hora) {
        return cb.and(
                raiz.get("status").in(AgendaConsultaService.ABERTOS),
                cb.or(cb.greaterThan(raiz.<LocalDate>get("data"), hoje),
                        cb.and(cb.equal(raiz.get("data"), hoje),
                                cb.greaterThanOrEqualTo(raiz.<LocalTime>get("horarioInicio"), hora))));
    }
}
