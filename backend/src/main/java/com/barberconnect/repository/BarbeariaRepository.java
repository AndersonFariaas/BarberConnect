package com.barberconnect.repository;

import com.barberconnect.model.Barbearia;
import com.barberconnect.model.StatusBarbearia;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BarbeariaRepository extends JpaRepository<Barbearia, Long>, JpaSpecificationExecutor<Barbearia> {

    List<Barbearia> findByProprietarioIdOrderByNomeAsc(Long proprietarioId);

    boolean existsByProprietarioIdAndStatus(Long proprietarioId, StatusBarbearia status);

    /**
     * Entre as barbearias informadas, as agendáveis (RN11): ATIVA, com pelo menos um dia de
     * funcionamento ativo e um barbeiro que atende (perfil e login ativos) associado a um serviço ativo.
     */
    @Query("""
            select b.id from Barbearia b
             where b.id in :ids and b.status = :ativa
               and exists (select h.id from HorarioFuncionamento h where h.barbearia = b and h.ativo = true)
               and exists (select br.id from Barbeiro br join br.servicos s
                            where br.barbearia = b and br.ativo = true and br.usuario.ativo = true
                              and s.ativo = true)
            """)
    Set<Long> idsAgendaveis(@Param("ids") Collection<Long> ids, @Param("ativa") StatusBarbearia ativa);

    /** Destaques (RN12): agendáveis, da mais recente para a mais antiga. */
    @Query("""
            select b from Barbearia b
             where b.status = :ativa
               and exists (select h.id from HorarioFuncionamento h where h.barbearia = b and h.ativo = true)
               and exists (select br.id from Barbeiro br join br.servicos s
                            where br.barbearia = b and br.ativo = true and br.usuario.ativo = true
                              and s.ativo = true)
             order by b.dataCriacao desc, b.id desc
            """)
    List<Barbearia> destaques(@Param("ativa") StatusBarbearia ativa, Pageable limite);

    @Query("select distinct b.cidade from Barbearia b where b.status = :status order by b.cidade")
    List<String> cidades(@Param("status") StatusBarbearia status);

    /** [cidade, bairro] das barbearias com o status informado. */
    @Query("select distinct b.cidade, b.bairro from Barbearia b where b.status = :status order by b.cidade, b.bairro")
    List<Object[]> bairros(@Param("status") StatusBarbearia status);

    /** [status, total] para as estatísticas do ADMIN. */
    @Query("select b.status, count(b) from Barbearia b group by b.status")
    List<Object[]> contarPorStatus();
}
