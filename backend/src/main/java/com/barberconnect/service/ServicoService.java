package com.barberconnect.service;

import com.barberconnect.dto.servico.ServicoRequest;
import com.barberconnect.dto.servico.ServicoResponse;
import com.barberconnect.exception.ConflitoException;
import com.barberconnect.exception.RecursoNaoEncontradoException;
import com.barberconnect.exception.RequisicaoInvalidaException;
import com.barberconnect.mapper.ServicoMapper;
import com.barberconnect.model.Barbearia;
import com.barberconnect.model.Servico;
import com.barberconnect.model.StatusBarbearia;
import com.barberconnect.repository.ServicoRepository;
import com.barberconnect.validation.Normalizacao;
import java.util.Collection;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** CRUD 4 — serviços (RF24, RN16). Desativar não afeta agendamentos existentes (snapshot, §3.6). */
@Service
@Transactional
public class ServicoService {

    private final ServicoRepository servicos;
    private final BarbeariaService barbeariaService;
    private final AutorizacaoService autorizacao;

    public ServicoService(ServicoRepository servicos, BarbeariaService barbeariaService, AutorizacaoService autorizacao) {
        this.servicos = servicos;
        this.barbeariaService = barbeariaService;
        this.autorizacao = autorizacao;
    }

    @Transactional(readOnly = true)
    public Servico buscarEntidade(Long id) {
        return servicos.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Serviço não encontrado."));
    }

    @Transactional(readOnly = true)
    public List<Servico> buscarTodos(Collection<Long> ids) {
        return servicos.findAllById(ids);
    }

    @Transactional(readOnly = true)
    public List<Servico> ativosDasBarbearias(Collection<Long> barbeariaIds) {
        return barbeariaIds.isEmpty() ? List.of() : servicos.findByBarbeariaIdInAndAtivoTrueOrderByNomeAsc(barbeariaIds);
    }

    @Transactional(readOnly = true)
    public List<String> nomesAtivos() {
        return servicos.nomesAtivos(StatusBarbearia.ATIVA);
    }

    /**
     * Público: serviços ativos de uma barbearia visível. Com incluirInativos, só o dono.
     * Com barbeiroId, apenas os que o barbeiro executa.
     */
    @Transactional(readOnly = true)
    public List<ServicoResponse> listar(Long barbeariaId, Long barbeiroId, boolean incluirInativos) {
        Barbearia barbearia = barbeariaService.buscarVisivel(barbeariaId);
        if (incluirInativos) {
            autorizacao.garantirDono(barbearia);
        }
        List<Servico> lista = incluirInativos
                ? servicos.findByBarbeariaIdOrderByNomeAsc(barbeariaId)
                : servicos.findByBarbeariaIdAndAtivoTrueOrderByNomeAsc(barbeariaId);
        if (barbeiroId != null) {
            var ids = servicos.doBarbeiro(barbeiroId).stream().map(Servico::getId).toList();
            lista = lista.stream().filter(s -> ids.contains(s.getId())).toList();
        }
        return lista.stream().map(ServicoMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ServicoResponse detalhar(Long id) {
        Servico servico = buscarEntidade(id);
        Barbearia barbearia = barbeariaService.buscarVisivel(servico.getBarbearia().getId());
        if (!servico.isAtivo() && !autorizacao.ehDono(barbearia) && !autorizacao.ehAdmin()) {
            throw new RecursoNaoEncontradoException("Serviço não encontrado.");
        }
        return ServicoMapper.toResponse(servico);
    }

    public ServicoResponse criar(ServicoRequest r) {
        if (r.barbeariaId() == null) {
            throw RequisicaoInvalidaException.campo("barbeariaId", "não deve ser nulo");
        }
        Barbearia barbearia = barbeariaService.buscarDoDono(r.barbeariaId());
        String nome = r.nome().trim();
        if (servicos.existsByBarbeariaIdAndNome(barbearia.getId(), nome)) {
            throw new ConflitoException("Já existe um serviço com este nome nesta barbearia.");
        }
        Servico servico = new Servico(barbearia);
        aplicar(servico, r, nome);
        return ServicoMapper.toResponse(servicos.saveAndFlush(servico));
    }

    /** Alterar preço ou duração não muda agendamentos existentes (RN29). */
    public ServicoResponse atualizar(Long id, ServicoRequest r) {
        Servico servico = buscarEntidade(id);
        autorizacao.garantirDono(servico.getBarbearia());
        String nome = r.nome().trim();
        if (servicos.existsByBarbeariaIdAndNomeAndIdNot(servico.getBarbearia().getId(), nome, id)) {
            throw new ConflitoException("Já existe um serviço com este nome nesta barbearia.");
        }
        aplicar(servico, r, nome);
        if (r.ativo() != null) {
            servico.setAtivo(r.ativo());
        }
        return ServicoMapper.toResponse(servicos.saveAndFlush(servico));
    }

    public void desativar(Long id) {
        Servico servico = buscarEntidade(id);
        autorizacao.garantirDono(servico.getBarbearia());
        servico.setAtivo(false);
    }

    private static void aplicar(Servico s, ServicoRequest r, String nome) {
        s.setNome(nome);
        s.setDescricao(Normalizacao.texto(r.descricao()));
        s.setPreco(r.preco());
        s.setDuracaoMinutos(r.duracaoMinutos());
    }
}
