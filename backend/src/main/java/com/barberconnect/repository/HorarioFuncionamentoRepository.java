package com.barberconnect.repository;

import com.barberconnect.model.HorarioFuncionamento;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HorarioFuncionamentoRepository extends JpaRepository<HorarioFuncionamento, Long> {

    List<HorarioFuncionamento> findByBarbeariaIdOrderByDiaSemanaAsc(Long barbeariaId);

    List<HorarioFuncionamento> findByBarbeariaIdInOrderByDiaSemanaAsc(Collection<Long> barbeariaIds);

    Optional<HorarioFuncionamento> findByBarbeariaIdAndDiaSemana(Long barbeariaId, Integer diaSemana);

    boolean existsByBarbeariaIdAndDiaSemana(Long barbeariaId, Integer diaSemana);
}
