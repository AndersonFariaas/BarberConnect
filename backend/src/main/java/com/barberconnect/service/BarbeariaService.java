package com.barberconnect.service;

import com.barberconnect.dto.barbearia.BarbeariaAdminResponse;
import com.barberconnect.dto.barbearia.BarbeariaRequest;
import com.barberconnect.dto.barbearia.StatusRequest;
import com.barberconnect.dto.comum.PageResponse;
import com.barberconnect.event.BarbeariaSuspensaEvent;
import com.barberconnect.exception.AcessoNegadoException;
import com.barberconnect.exception.ConflitoException;
import com.barberconnect.exception.RecursoNaoEncontradoException;
import com.barberconnect.exception.RequisicaoInvalidaException;
import com.barberconnect.mapper.BarbeariaMapper;
import com.barberconnect.model.Barbearia;
import com.barberconnect.model.StatusBarbearia;
import com.barberconnect.repository.BarbeariaRepository;
import com.barberconnect.validation.Normalizacao;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/** CRUD 2 — barbearias: criação, edição, status (RN09) e imagem. As consultas públicas ficam no VitrineService. */
@Service
@Transactional
public class BarbeariaService {

    private static final Set<String> ORDENACOES_ADMIN = Set.of("nome", "cidade", "status", "dataCriacao");

    private final BarbeariaRepository barbearias;
    private final UsuarioService usuarioService;
    private final AutorizacaoService autorizacao;
    private final AgendaConsultaService agenda;
    private final ImagemService imagens;
    private final ApplicationEventPublisher eventos;

    public BarbeariaService(BarbeariaRepository barbearias, UsuarioService usuarioService, AutorizacaoService autorizacao,
                            AgendaConsultaService agenda, ImagemService imagens, ApplicationEventPublisher eventos) {
        this.barbearias = barbearias;
        this.usuarioService = usuarioService;
        this.autorizacao = autorizacao;
        this.agenda = agenda;
        this.imagens = imagens;
        this.eventos = eventos;
    }

    @Transactional(readOnly = true)
    public Barbearia buscarEntidade(Long id) {
        return barbearias.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Barbearia não encontrada."));
    }

    /** Para gestão (barbeiros, serviços, horários): a barbearia precisa ser do usuário autenticado. */
    @Transactional(readOnly = true)
    public Barbearia buscarDoDono(Long id) {
        Barbearia barbearia = buscarEntidade(id);
        autorizacao.garantirDono(barbearia);
        return barbearia;
    }

    /** Visível ao público se ATIVA; nos demais status, apenas ao dono e ao ADMIN (senão 404). */
    @Transactional(readOnly = true)
    public Barbearia buscarVisivel(Long id) {
        Barbearia barbearia = buscarEntidade(id);
        if (barbearia.getStatus() != StatusBarbearia.ATIVA && !autorizacao.ehDono(barbearia) && !autorizacao.ehAdmin()) {
            throw new RecursoNaoEncontradoException("Barbearia não encontrada.");
        }
        return barbearia;
    }

    public Barbearia criar(BarbeariaRequest r) {
        Barbearia barbearia = new Barbearia(usuarioService.buscarEntidade(autorizacao.usuario().id()));
        aplicar(barbearia, r);
        return barbearias.saveAndFlush(barbearia);
    }

    public Barbearia atualizar(Long id, BarbeariaRequest r) {
        Barbearia barbearia = buscarEntidade(id);
        autorizacao.garantirDonoOuAdmin(barbearia);
        aplicar(barbearia, r);
        return barbearias.saveAndFlush(barbearia);
    }

    /** DELETE = INATIVA (RN09), recusado com agendamentos futuros ativos (§3.6). */
    public void inativar(Long id) {
        Barbearia barbearia = buscarEntidade(id);
        autorizacao.garantirDono(barbearia);
        mudarStatusComoDono(barbearia, StatusBarbearia.INATIVA);
    }

    /**
     * Proprietário: ATIVA ↔ INATIVA (não mexe em SUSPENSA). ADMIN: suspende (com motivo) e retira a
     * suspensão; ao suspender, os agendamentos futuros são cancelados pelo SISTEMA.
     */
    public Barbearia alterarStatus(Long id, StatusRequest r) {
        Barbearia barbearia = buscarEntidade(id);
        if (autorizacao.ehAdmin()) {
            mudarStatusComoAdmin(barbearia, r);
        } else {
            autorizacao.garantirDono(barbearia);
            mudarStatusComoDono(barbearia, r.status());
        }
        return barbearias.saveAndFlush(barbearia);
    }

    public Barbearia atualizarImagem(Long id, MultipartFile arquivo) {
        Barbearia barbearia = buscarEntidade(id);
        autorizacao.garantirDono(barbearia);
        String anterior = barbearia.getImagem();
        barbearia.setImagem(imagens.salvar(arquivo));
        barbearias.saveAndFlush(barbearia);
        imagens.remover(anterior);
        return barbearia;
    }

    @Transactional(readOnly = true)
    public PageResponse<BarbeariaAdminResponse> listarAdmin(StatusBarbearia status, String cidade, String nome,
                                                            Pageable pageable) {
        Pageable pagina = Paginacao.validar(pageable, ORDENACOES_ADMIN, Sort.by("nome"));
        Specification<Barbearia> filtro = (raiz, consulta, cb) -> {
            List<Predicate> condicoes = new ArrayList<>();
            if (status != null) {
                condicoes.add(cb.equal(raiz.get("status"), status));
            }
            if (Normalizacao.texto(cidade) != null) {
                condicoes.add(cb.equal(raiz.get("cidade"), cidade.trim()));
            }
            if (Normalizacao.texto(nome) != null) {
                condicoes.add(cb.like(raiz.get("nome"), "%" + Especificacoes.escaparLike(nome.trim()) + "%", '\\'));
            }
            return cb.and(condicoes.toArray(Predicate[]::new));
        };
        return PageResponse.de(barbearias.findAll(filtro, pagina), BarbeariaMapper::toAdmin);
    }

    // ------------------------------------------------------------------ regras de status

    private void mudarStatusComoDono(Barbearia barbearia, StatusBarbearia novo) {
        if (barbearia.getStatus() == StatusBarbearia.SUSPENSA) {
            throw new AcessoNegadoException("Esta barbearia foi suspensa pela administração e não pode ser alterada.");
        }
        if (novo == StatusBarbearia.SUSPENSA) {
            throw new AcessoNegadoException("Apenas a administração pode suspender uma barbearia.");
        }
        if (novo == StatusBarbearia.INATIVA && barbearia.getStatus() == StatusBarbearia.ATIVA) {
            long futuros = agenda.contarFuturosDaBarbearia(barbearia.getId());
            if (futuros > 0) {
                throw new ConflitoException("A barbearia tem " + futuros
                        + " agendamento(s) futuro(s). Cancele-os antes de inativá-la.").com("quantidade", futuros);
            }
        }
        barbearia.setStatus(novo);
    }

    private void mudarStatusComoAdmin(Barbearia barbearia, StatusRequest r) {
        StatusBarbearia atual = barbearia.getStatus();
        if (r.status() == StatusBarbearia.SUSPENSA) {
            if (Normalizacao.texto(r.motivo()) == null) {
                throw RequisicaoInvalidaException.campo("motivo", "informe o motivo da suspensão");
            }
            if (atual != StatusBarbearia.SUSPENSA) {
                barbearia.setStatus(StatusBarbearia.SUSPENSA);
                eventos.publishEvent(new BarbeariaSuspensaEvent(barbearia.getId()));
            }
        } else if (r.status() == StatusBarbearia.ATIVA) {
            barbearia.setStatus(StatusBarbearia.ATIVA);
        } else {
            throw RequisicaoInvalidaException.campo("status",
                    "a administração suspende (SUSPENSA) ou reativa (ATIVA) barbearias");
        }
    }

    private static void aplicar(Barbearia b, BarbeariaRequest r) {
        b.setNome(r.nome().trim());
        b.setDescricao(Normalizacao.texto(r.descricao()));
        b.setTelefone(Normalizacao.telefone(r.telefone()));
        b.setEmail(Normalizacao.email(Normalizacao.texto(r.email())));
        b.setEndereco(r.endereco().trim());
        b.setNumero(r.numero().trim());
        b.setComplemento(Normalizacao.texto(r.complemento()));
        b.setBairro(r.bairro().trim());
        b.setCidade(r.cidade().trim());
        b.setEstado(Normalizacao.uf(r.estado()));
        b.setCep(Normalizacao.digitos(r.cep()));
    }
}
