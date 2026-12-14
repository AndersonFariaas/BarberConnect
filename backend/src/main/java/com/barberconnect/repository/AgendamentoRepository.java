package com.barberconnect.repository;

import com.barberconnect.model.Agendamento;
import com.barberconnect.model.StatusAgendamento;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * "Futuro" = início em ou depois de agora (data > hoje, ou hoje com início >= hora atual).
 * "Ativo" = status que ocupa a agenda; nas contagens de futuros, apenas PENDING/CONFIRMED.
 */
public interface AgendamentoRepository extends JpaRepository<Agendamento, Long>, JpaSpecificationExecutor<Agendamento> {

    String FUTURO = "(a.data > :hoje or (a.data = :hoje and a.horarioInicio >= :hora))";

    @Override
    @EntityGraph(attributePaths = {"cliente", "barbearia", "barbeiro", "barbeiro.usuario", "servico"})
    Page<Agendamento> findAll(Specification<Agendamento> spec, Pageable pageable);

    @Query("""
            select a from Agendamento a join fetch a.cliente join fetch a.barbearia br
              join fetch br.proprietario join fetch a.barbeiro b join fetch b.usuario join fetch a.servico
             where a.id = :id
            """)
    Optional<Agendamento> findDetalhado(@Param("id") Long id);

    /** Agendamentos que ocupam a agenda do barbeiro no período (todos, exceto CANCELLED). */
    @Query("""
            select a from Agendamento a join fetch a.cliente join fetch a.servico
             where a.barbeiro.id = :barbeiroId and a.data between :inicio and :fim and a.status <> :cancelado
             order by a.data, a.horarioInicio
            """)
    List<Agendamento> ocupandoAgendaDoBarbeiro(@Param("barbeiroId") Long barbeiroId, @Param("inicio") LocalDate inicio,
                                               @Param("fim") LocalDate fim, @Param("cancelado") StatusAgendamento cancelado);

    @Query("""
            select a from Agendamento a
             where a.cliente.id = :clienteId and a.data = :data and a.status <> :cancelado
            """)
    List<Agendamento> ocupandoAgendaDoClienteNaData(@Param("clienteId") Long clienteId, @Param("data") LocalDate data,
                                                    @Param("cancelado") StatusAgendamento cancelado);

    @Query("select count(a) from Agendamento a where a.cliente.id = :id and a.status in :abertos and " + FUTURO)
    long contarFuturosDoCliente(@Param("id") Long clienteId, @Param("abertos") Collection<StatusAgendamento> abertos,
                                @Param("hoje") LocalDate hoje, @Param("hora") LocalTime hora);

    @Query("select count(a) from Agendamento a where a.barbeiro.id = :id and a.status in :abertos and " + FUTURO)
    long contarFuturosDoBarbeiro(@Param("id") Long barbeiroId, @Param("abertos") Collection<StatusAgendamento> abertos,
                                 @Param("hoje") LocalDate hoje, @Param("hora") LocalTime hora);

    @Query("select count(a) from Agendamento a where a.barbearia.id = :id and a.status in :abertos and " + FUTURO)
    long contarFuturosDaBarbearia(@Param("id") Long barbeariaId, @Param("abertos") Collection<StatusAgendamento> abertos,
                                  @Param("hoje") LocalDate hoje, @Param("hora") LocalTime hora);

    @Query("select a from Agendamento a where a.barbearia.id = :id and a.status in :abertos and " + FUTURO)
    List<Agendamento> futurosDaBarbearia(@Param("id") Long barbeariaId, @Param("abertos") Collection<StatusAgendamento> abertos,
                                         @Param("hoje") LocalDate hoje, @Param("hora") LocalTime hora);

    @Query("select a from Agendamento a where a.cliente.id = :id and a.status in :abertos and " + FUTURO)
    List<Agendamento> futurosDoCliente(@Param("id") Long clienteId, @Param("abertos") Collection<StatusAgendamento> abertos,
                                       @Param("hoje") LocalDate hoje, @Param("hora") LocalTime hora);

    @Query("select a from Agendamento a where a.barbeiro.usuario.id = :id and a.status in :abertos and " + FUTURO)
    List<Agendamento> futurosDoUsuarioBarbeiro(@Param("id") Long usuarioId,
                                               @Param("abertos") Collection<StatusAgendamento> abertos,
                                               @Param("hoje") LocalDate hoje, @Param("hora") LocalTime hora);

    /** [status, total] de todos os agendamentos (estatísticas do ADMIN). */
    @Query("select a.status, count(a) from Agendamento a group by a.status")
    List<Object[]> contarPorStatus();

    /** [status, total] dos agendamentos com data no período. */
    @Query("select a.status, count(a) from Agendamento a where a.data between :inicio and :fim group by a.status")
    List<Object[]> contarPorStatusNoPeriodo(@Param("inicio") LocalDate inicio, @Param("fim") LocalDate fim);
}
