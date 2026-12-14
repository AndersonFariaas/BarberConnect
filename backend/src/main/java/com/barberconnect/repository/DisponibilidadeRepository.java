package com.barberconnect.repository;

import com.barberconnect.model.Disponibilidade;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DisponibilidadeRepository extends JpaRepository<Disponibilidade, Long> {

    @Query("""
            select d from Disponibilidade d join fetch d.criadoPor
             where d.barbeiro.id = :barbeiroId and d.data between :inicio and :fim
             order by d.data, d.horaInicio
            """)
    List<Disponibilidade> doPeriodo(@Param("barbeiroId") Long barbeiroId,
                                    @Param("inicio") LocalDate inicio, @Param("fim") LocalDate fim);

    @Query("""
            select d from Disponibilidade d join fetch d.barbeiro b join fetch b.usuario join fetch d.criadoPor
             where b.usuario.id = :usuarioId and d.data >= :desde
             order by d.data, d.horaInicio
            """)
    List<Disponibilidade> futurasDoUsuarioBarbeiro(@Param("usuarioId") Long usuarioId, @Param("desde") LocalDate desde);
}
