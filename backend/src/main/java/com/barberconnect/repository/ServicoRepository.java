package com.barberconnect.repository;

import com.barberconnect.model.Servico;
import com.barberconnect.model.StatusBarbearia;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ServicoRepository extends JpaRepository<Servico, Long> {

    List<Servico> findByBarbeariaIdOrderByNomeAsc(Long barbeariaId);

    List<Servico> findByBarbeariaIdAndAtivoTrueOrderByNomeAsc(Long barbeariaId);

    List<Servico> findByBarbeariaIdInAndAtivoTrueOrderByNomeAsc(Collection<Long> barbeariaIds);

    /** A collation utf8mb4_0900_ai_ci torna a comparação insensível a maiúsculas e acentos. */
    boolean existsByBarbeariaIdAndNome(Long barbeariaId, String nome);

    boolean existsByBarbeariaIdAndNomeAndIdNot(Long barbeariaId, String nome, Long id);

    long countByBarbeariaIdAndAtivoTrue(Long barbeariaId);

    /** Serviços associados ao barbeiro (tabela barbeiro_servicos). */
    @Query("select s from Barbeiro b join b.servicos s where b.id = :barbeiroId order by s.nome")
    List<Servico> doBarbeiro(@Param("barbeiroId") Long barbeiroId);

    @Query("""
            select distinct s.nome from Servico s
             where s.ativo = true and s.barbearia.status = :status
             order by s.nome
            """)
    List<String> nomesAtivos(@Param("status") StatusBarbearia status);
}
