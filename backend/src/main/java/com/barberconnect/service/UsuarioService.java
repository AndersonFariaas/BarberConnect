package com.barberconnect.service;

import com.barberconnect.dto.comum.PageResponse;
import com.barberconnect.dto.usuario.PerfilRequest;
import com.barberconnect.dto.usuario.SenhaProvisoriaRequest;
import com.barberconnect.dto.usuario.UsuarioAtualizarRequest;
import com.barberconnect.dto.usuario.UsuarioCriarRequest;
import com.barberconnect.dto.usuario.UsuarioResponse;
import com.barberconnect.event.UsuarioDesativadoEvent;
import com.barberconnect.exception.ConflitoException;
import com.barberconnect.exception.RecursoNaoEncontradoException;
import com.barberconnect.exception.RequisicaoInvalidaException;
import com.barberconnect.mapper.UsuarioMapper;
import com.barberconnect.model.Role;
import com.barberconnect.model.StatusBarbearia;
import com.barberconnect.model.Usuario;
import com.barberconnect.repository.BarbeariaRepository;
import com.barberconnect.repository.UsuarioRepository;
import com.barberconnect.validation.Normalizacao;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import jakarta.persistence.criteria.Predicate;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** CRUD 1 — usuários (RF28, RF30) e operações sobre a própria conta (RF05). */
@Service
@Transactional
public class UsuarioService {

    private static final Set<String> ORDENACOES = Set.of("nome", "email", "role", "dataCriacao");

    private final UsuarioRepository usuarios;
    private final BarbeariaRepository barbearias;
    private final PasswordEncoder passwordEncoder;
    private final AutorizacaoService autorizacao;
    private final ApplicationEventPublisher eventos;
    private final Clock clock;

    public UsuarioService(UsuarioRepository usuarios, BarbeariaRepository barbearias, PasswordEncoder passwordEncoder,
                          AutorizacaoService autorizacao, ApplicationEventPublisher eventos, Clock clock) {
        this.clock = clock;
        this.usuarios = usuarios;
        this.barbearias = barbearias;
        this.passwordEncoder = passwordEncoder;
        this.autorizacao = autorizacao;
        this.eventos = eventos;
    }

    // ------------------------------------------------------------------ uso interno dos outros módulos

    @Transactional(readOnly = true)
    public Usuario buscarEntidade(Long id) {
        return usuarios.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
    }

    /** SELECT ... FOR UPDATE na linha do usuário (serializa reservas do mesmo cliente). */
    public Usuario bloquearParaAtualizacao(Long id) {
        return usuarios.findByIdParaAtualizacao(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
    }

    /** Cria a conta com e-mail normalizado e senha em hash BCrypt (409 se o e-mail já existir). */
    public Usuario criarConta(String nome, String email, String telefone, String senha, Role role,
                              boolean senhaProvisoria, Instant termosAceitosEm) {
        String emailNormalizado = Normalizacao.email(email);
        if (usuarios.existsByEmail(emailNormalizado)) {
            throw new ConflitoException("Este e-mail já está cadastrado.");
        }
        Usuario usuario = new Usuario(nome.trim(), emailNormalizado, passwordEncoder.encode(senha),
                Normalizacao.telefone(telefone), role);
        usuario.setDeveAlterarSenha(senhaProvisoria);
        usuario.setTermosAceitosEm(termosAceitosEm);
        return usuarios.saveAndFlush(usuario);
    }

    // ------------------------------------------------------------------ ADMIN

    @Transactional(readOnly = true)
    public PageResponse<UsuarioResponse> listar(String busca, Role role, Boolean ativo, Pageable pageable) {
        Pageable pagina = Paginacao.validar(pageable, ORDENACOES, Sort.by("nome"));
        Specification<Usuario> filtro = (raiz, consulta, cb) -> {
            List<Predicate> condicoes = new ArrayList<>();
            String termo = Normalizacao.texto(busca);
            if (termo != null) {
                String padrao = "%" + Especificacoes.escaparLike(termo) + "%";
                condicoes.add(cb.or(cb.like(raiz.get("nome"), padrao, '\\'), cb.like(raiz.get("email"), padrao, '\\')));
            }
            if (role != null) {
                condicoes.add(cb.equal(raiz.get("role"), role));
            }
            if (ativo != null) {
                condicoes.add(cb.equal(raiz.get("ativo"), ativo));
            }
            return cb.and(condicoes.toArray(Predicate[]::new));
        };
        return PageResponse.de(usuarios.findAll(filtro, pagina), UsuarioMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public UsuarioResponse detalhar(Long id) {
        return UsuarioMapper.toResponse(buscarEntidade(id));
    }

    /** BARBEIRO não é criado aqui: nasce vinculado a uma barbearia, em /api/barbeiros. */
    public UsuarioResponse criar(UsuarioCriarRequest r) {
        if (r.role() == Role.BARBEIRO) {
            throw RequisicaoInvalidaException.campo("role",
                    "barbeiros são cadastrados pelo proprietário da barbearia");
        }
        Usuario usuario = criarConta(r.nome(), r.email(), r.telefone(), r.senhaProvisoria(), r.role(), true, null);
        return UsuarioMapper.toResponse(usuario);
    }

    public UsuarioResponse atualizar(Long id, UsuarioAtualizarRequest r) {
        Usuario usuario = buscarEntidade(id);
        String email = Normalizacao.email(r.email());
        if (usuarios.existsByEmailAndIdNot(email, id)) {
            throw new ConflitoException("Este e-mail já está cadastrado.");
        }
        usuario.setNome(r.nome().trim());
        usuario.setEmail(email);
        usuario.setTelefone(Normalizacao.telefone(r.telefone()));
        if (usuario.isAtivo() && !r.ativo()) {
            desativar(usuario);
        } else if (!usuario.isAtivo() && r.ativo()) {
            usuario.setAtivo(true);
        }
        return UsuarioMapper.toResponse(usuarios.saveAndFlush(usuario));
    }

    /** Exclusão lógica com os efeitos de requisitos.md §3.6 e as travas da RN07. */
    public void desativar(Long id) {
        Usuario usuario = buscarEntidade(id);
        if (usuario.isAtivo()) {
            desativar(usuario);
        }
    }

    public void definirSenhaProvisoria(Long id, SenhaProvisoriaRequest r) {
        Usuario usuario = buscarEntidade(id);
        // As sessões abertas caem: quem tinha o token antigo precisa entrar com a senha provisória (ADR-23)
        usuario.trocarSenha(passwordEncoder.encode(r.senhaProvisoria()), clock.instant());
        usuario.setDeveAlterarSenha(true);
    }

    private void desativar(Usuario usuario) {
        switch (usuario.getRole()) {
            case ADMIN -> {
                if (usuario.getId().equals(autorizacao.usuario().id())) {
                    throw new ConflitoException("Você não pode desativar a sua própria conta de administrador.");
                }
                if (usuarios.countByRoleAndAtivoTrue(Role.ADMIN) <= 1) {
                    throw new ConflitoException("Não é possível desativar o último administrador ativo.");
                }
            }
            case PROPRIETARIO -> {
                if (barbearias.existsByProprietarioIdAndStatus(usuario.getId(), StatusBarbearia.ATIVA)) {
                    throw new ConflitoException(
                            "Este proprietário tem barbearias ativas. Suspenda-as antes de desativar a conta.");
                }
            }
            default -> { }
        }
        usuario.setAtivo(false);
        // Cancela os agendamentos futuros do cliente/barbeiro (AgendamentoService escuta o evento)
        eventos.publishEvent(new UsuarioDesativadoEvent(usuario.getId(), usuario.getRole()));
    }

    // ------------------------------------------------------------------ própria conta

    public UsuarioResponse atualizarPerfil(PerfilRequest r) {
        Usuario usuario = buscarEntidade(autorizacao.usuario().id());
        usuario.setNome(r.nome().trim());
        usuario.setTelefone(Normalizacao.telefone(r.telefone()));
        return UsuarioMapper.toResponse(usuarios.saveAndFlush(usuario));
    }
}
