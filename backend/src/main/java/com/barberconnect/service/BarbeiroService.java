package com.barberconnect.service;

import com.barberconnect.dto.auth.MeResponse;
import com.barberconnect.dto.barbeiro.BarbeiroAtualizarRequest;
import com.barberconnect.dto.barbeiro.BarbeiroCriarRequest;
import com.barberconnect.dto.barbeiro.BarbeiroResponse;
import com.barberconnect.exception.AcessoNegadoException;
import com.barberconnect.exception.ConflitoException;
import com.barberconnect.exception.RecursoNaoEncontradoException;
import com.barberconnect.exception.RegraNegocioException;
import com.barberconnect.exception.RequisicaoInvalidaException;
import com.barberconnect.mapper.BarbeiroMapper;
import com.barberconnect.model.Barbearia;
import com.barberconnect.model.Barbeiro;
import com.barberconnect.model.Role;
import com.barberconnect.model.Servico;
import com.barberconnect.model.StatusBarbearia;
import com.barberconnect.model.Usuario;
import com.barberconnect.repository.BarbeiroRepository;
import com.barberconnect.validation.Normalizacao;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** CRUD 3 — barbeiros (RF23, RF25, RN14, RN15, RN17, RN18). */
@Service
@Transactional
public class BarbeiroService {

    private final BarbeiroRepository barbeiros;
    private final BarbeariaService barbeariaService;
    private final ServicoService servicoService;
    private final UsuarioService usuarioService;
    private final AutorizacaoService autorizacao;
    private final AgendaConsultaService agenda;

    public BarbeiroService(BarbeiroRepository barbeiros, BarbeariaService barbeariaService, ServicoService servicoService,
                           UsuarioService usuarioService, AutorizacaoService autorizacao, AgendaConsultaService agenda) {
        this.barbeiros = barbeiros;
        this.barbeariaService = barbeariaService;
        this.servicoService = servicoService;
        this.usuarioService = usuarioService;
        this.autorizacao = autorizacao;
        this.agenda = agenda;
    }

    // ------------------------------------------------------------------ uso interno

    @Transactional(readOnly = true)
    public Barbeiro buscarEntidade(Long id) {
        return barbeiros.findDetalhado(id).orElseThrow(() -> new RecursoNaoEncontradoException("Barbeiro não encontrado."));
    }

    /** SELECT ... FOR UPDATE: primeira instrução das transações que alteram a agenda do barbeiro. */
    public Barbeiro bloquearParaAgenda(Long id) {
        return barbeiros.findByIdParaAtualizacao(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Barbeiro não encontrado."));
    }

    /** Barbeiro que pode receber agendamentos, numa barbearia ATIVA (senão 404 para o público). */
    @Transactional(readOnly = true)
    public Barbeiro buscarAtendendo(Long id) {
        Barbeiro barbeiro = buscarEntidade(id);
        if (!barbeiro.isAtende() || barbeiro.getBarbearia().getStatus() != StatusBarbearia.ATIVA) {
            throw new RecursoNaoEncontradoException("Barbeiro não encontrado.");
        }
        return barbeiro;
    }

    @Transactional(readOnly = true)
    public List<Barbeiro> atendendoNas(Collection<Long> barbeariaIds) {
        return barbeariaIds.isEmpty() ? List.of() : barbeiros.listarAtendendoNas(barbeariaIds);
    }

    @Transactional(readOnly = true)
    public List<Barbeiro> doUsuario(Long usuarioId) {
        return barbeiros.findByUsuarioId(usuarioId);
    }

    @Transactional(readOnly = true)
    public List<MeResponse.PerfilBarbeiro> perfisDoUsuario(Long usuarioId) {
        return barbeiros.findByUsuarioId(usuarioId).stream()
                .map(b -> new MeResponse.PerfilBarbeiro(b.getId(), b.getBarbearia().getId(), b.getBarbearia().getNome(),
                        b.isAtivo()))
                .toList();
    }

    // ------------------------------------------------------------------ API

    /** Público: barbeiros que atendem numa barbearia visível. Com incluirInativos, só o dono. */
    @Transactional(readOnly = true)
    public List<BarbeiroResponse> listar(Long barbeariaId, boolean incluirInativos) {
        Barbearia barbearia = barbeariaService.buscarVisivel(barbeariaId);
        if (incluirInativos) {
            autorizacao.garantirDono(barbearia);
        }
        return barbeiros.listarDaBarbearia(barbeariaId, incluirInativos).stream()
                .map(b -> BarbeiroMapper.toResponse(b, incluirInativos))
                .toList();
    }

    @Transactional(readOnly = true)
    public BarbeiroResponse detalhar(Long id) {
        Barbeiro barbeiro = buscarEntidade(id);
        boolean gestor = autorizacao.ehDono(barbeiro.getBarbearia()) || autorizacao.ehProprioBarbeiro(barbeiro)
                || autorizacao.ehAdmin();
        if (!gestor && (!barbeiro.isAtende() || barbeiro.getBarbearia().getStatus() != StatusBarbearia.ATIVA)) {
            throw new RecursoNaoEncontradoException("Barbeiro não encontrado.");
        }
        return BarbeiroMapper.toResponse(barbeiro, gestor);
    }

    /** Cria um usuário BARBEIRO com senha provisória, ou vincula o próprio proprietário (RN14). */
    public BarbeiroResponse criar(BarbeiroCriarRequest r) {
        Barbearia barbearia = barbeariaService.buscarDoDono(r.barbeariaId());
        Usuario usuario;
        if (r.vincularProprietario()) {
            usuario = usuarioService.buscarEntidade(autorizacao.usuario().id());
            if (barbeiros.existsByUsuarioIdAndBarbeariaId(usuario.getId(), barbearia.getId())) {
                throw new ConflitoException("Você já está cadastrado como barbeiro nesta barbearia.");
            }
        } else {
            exigirDadosDoNovoBarbeiro(r);
            usuario = usuarioService.criarConta(r.nome(), r.email(), r.telefone(), r.senhaProvisoria(), Role.BARBEIRO,
                    true, null);
        }
        Barbeiro barbeiro = new Barbeiro(usuario, barbearia);
        barbeiro.setDescricao(Normalizacao.texto(r.descricao()));
        barbeiro.setEspecialidade(Normalizacao.texto(r.especialidade()));
        definirServicos(barbeiro, r.servicoIds());
        return BarbeiroMapper.toResponse(barbeiros.saveAndFlush(barbeiro), true);
    }

    /** Dono: dados profissionais, serviços e ativo. Próprio barbeiro: descrição e especialidade (RN18). */
    public BarbeiroResponse atualizar(Long id, BarbeiroAtualizarRequest r) {
        Barbeiro barbeiro = buscarEntidade(id);
        boolean dono = autorizacao.ehDono(barbeiro.getBarbearia());
        if (!dono && !autorizacao.ehProprioBarbeiro(barbeiro)) {
            throw new AcessoNegadoException("Você não pode editar este barbeiro.");
        }
        if (!dono && (r.servicoIds() != null || r.ativo() != null)) {
            throw new AcessoNegadoException("Serviços e situação do barbeiro são definidos pelo proprietário.");
        }
        // nulo = mantém; texto vazio = apaga
        if (r.descricao() != null) {
            barbeiro.setDescricao(Normalizacao.texto(r.descricao()));
        }
        if (r.especialidade() != null) {
            barbeiro.setEspecialidade(Normalizacao.texto(r.especialidade()));
        }
        if (r.servicoIds() != null) {
            definirServicos(barbeiro, r.servicoIds());
        }
        if (r.ativo() != null && r.ativo() != barbeiro.isAtivo()) {
            if (r.ativo()) {
                reativar(barbeiro);
            } else {
                desativar(barbeiro);
            }
        }
        return BarbeiroMapper.toResponse(barbeiros.saveAndFlush(barbeiro), true);
    }

    public void desativar(Long id) {
        Barbeiro barbeiro = buscarEntidade(id);
        autorizacao.garantirDono(barbeiro.getBarbearia());
        if (barbeiro.isAtivo()) {
            desativar(barbeiro);
        }
    }

    // ------------------------------------------------------------------ regras

    /** §3.6: recusado com agendamentos futuros. RN17: um BARBEIRO desativado perde também o login. */
    private void desativar(Barbeiro barbeiro) {
        long futuros = agenda.contarFuturosDoBarbeiro(barbeiro.getId());
        if (futuros > 0) {
            throw new ConflitoException("O barbeiro tem " + futuros
                    + " agendamento(s) futuro(s). Cancele-os antes de desativá-lo.").com("quantidade", futuros);
        }
        barbeiro.setAtivo(false);
        if (barbeiro.getUsuario().getRole() == Role.BARBEIRO) {
            barbeiro.getUsuario().setAtivo(false);
        }
    }

    private void reativar(Barbeiro barbeiro) {
        barbeiro.setAtivo(true);
        if (barbeiro.getUsuario().getRole() == Role.BARBEIRO) {
            barbeiro.getUsuario().setAtivo(true);
        }
    }

    /** RN15: só serviços da mesma barbearia. */
    private void definirServicos(Barbeiro barbeiro, List<Long> servicoIds) {
        barbeiro.getServicos().clear();
        if (servicoIds == null || servicoIds.isEmpty()) {
            return;
        }
        var ids = new HashSet<>(servicoIds);
        List<Servico> encontrados = servicoService.buscarTodos(ids);
        if (encontrados.size() != ids.size()
                || encontrados.stream().anyMatch(s -> !s.getBarbearia().getId().equals(barbeiro.getBarbearia().getId()))) {
            throw new RegraNegocioException("Todos os serviços precisam existir e pertencer a esta barbearia.");
        }
        barbeiro.getServicos().addAll(encontrados);
    }

    private static void exigirDadosDoNovoBarbeiro(BarbeiroCriarRequest r) {
        Map<String, String> faltando = new LinkedHashMap<>();
        if (Normalizacao.texto(r.nome()) == null) {
            faltando.put("nome", "não deve estar em branco");
        }
        if (Normalizacao.texto(r.email()) == null) {
            faltando.put("email", "não deve estar em branco");
        }
        if (Normalizacao.texto(r.senhaProvisoria()) == null) {
            faltando.put("senhaProvisoria", "não deve estar em branco");
        }
        if (!faltando.isEmpty()) {
            throw new RequisicaoInvalidaException("Um ou mais campos estão inválidos.").com("campos",
                    faltando.entrySet().stream().map(e -> Map.of("campo", e.getKey(), "mensagem", e.getValue())).toList());
        }
    }
}
