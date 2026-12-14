package com.barberconnect.repository;

import com.barberconnect.model.Role;
import com.barberconnect.model.Usuario;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

public interface UsuarioRepository extends JpaRepository<Usuario, Long>, JpaSpecificationExecutor<Usuario> {

    Optional<Usuario> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    boolean existsByRole(Role role);

    long countByRoleAndAtivoTrue(Role role);

    /** Serializa operações do mesmo cliente (limite de futuros e sobreposição — RN31). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "5000"))
    @Query("select u from Usuario u where u.id = :id")
    Optional<Usuario> findByIdParaAtualizacao(@Param("id") Long id);

    /** [role, ativo, total] para as estatísticas do ADMIN. */
    @Query("select u.role, u.ativo, count(u) from Usuario u group by u.role, u.ativo")
    List<Object[]> contarPorRoleEAtivo();
}
