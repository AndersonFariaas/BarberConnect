package com.barberconnect.repository;

import com.barberconnect.model.Barbeiro;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

public interface BarbeiroRepository extends JpaRepository<Barbeiro, Long> {

    /**
     * SELECT ... FOR UPDATE na linha do barbeiro: primeira instrução das transações que alteram a
     * agenda dele (reservas, reagendamentos e bloqueios), serializando-as (arquitetura.md §8.2).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "5000"))
    @Query("select b from Barbeiro b where b.id = :id")
    Optional<Barbeiro> findByIdParaAtualizacao(@Param("id") Long id);

    @Query("""
            select b from Barbeiro b join fetch b.usuario join fetch b.barbearia left join fetch b.servicos
             where b.id = :id
            """)
    Optional<Barbeiro> findDetalhado(@Param("id") Long id);

    @Query("""
            select distinct b from Barbeiro b join fetch b.usuario u left join fetch b.servicos
             where b.barbearia.id = :barbeariaId
               and (:todos = true or (b.ativo = true and u.ativo = true))
             order by u.nome
            """)
    List<Barbeiro> listarDaBarbearia(@Param("barbeariaId") Long barbeariaId, @Param("todos") boolean todos);

    /** Barbeiros que atendem nas barbearias informadas (vitrine, sem N+1). */
    @Query("""
            select distinct b from Barbeiro b join fetch b.usuario u left join fetch b.servicos
             where b.barbearia.id in :barbeariaIds and b.ativo = true and u.ativo = true
            """)
    List<Barbeiro> listarAtendendoNas(@Param("barbeariaIds") Collection<Long> barbeariaIds);

    @Query("select b from Barbeiro b join fetch b.barbearia where b.usuario.id = :usuarioId")
    List<Barbeiro> findByUsuarioId(@Param("usuarioId") Long usuarioId);

    boolean existsByUsuarioIdAndBarbeariaId(Long usuarioId, Long barbeariaId);

    long countByBarbeariaIdAndAtivoTrue(Long barbeariaId);
}
