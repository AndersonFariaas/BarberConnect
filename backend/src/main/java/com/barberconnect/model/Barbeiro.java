package com.barberconnect.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/** Perfil profissional de um usuário numa barbearia (RN14). */
@Entity
@Table(name = "barbeiros")
public class Barbeiro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "barbearia_id", nullable = false)
    private Barbearia barbearia;

    @Column(length = 500)
    private String descricao;

    @Column(length = 100)
    private String especialidade;

    @Column(nullable = false)
    private boolean ativo = true;

    /** Serviços que o barbeiro executa (RN15). A PK composta da tabela impede duplicatas. */
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "barbeiro_servicos",
            joinColumns = @JoinColumn(name = "barbeiro_id"),
            inverseJoinColumns = @JoinColumn(name = "servico_id"))
    private Set<Servico> servicos = new HashSet<>();

    @CreationTimestamp
    @Column(name = "data_criacao", nullable = false, updatable = false)
    private Instant dataCriacao;

    @UpdateTimestamp
    @Column(name = "data_atualizacao", nullable = false)
    private Instant dataAtualizacao;

    protected Barbeiro() {
    }

    public Barbeiro(Usuario usuario, Barbearia barbearia) {
        this.usuario = usuario;
        this.barbearia = barbearia;
    }

    /** Pode receber agendamentos: perfil ativo e login ativo. */
    public boolean isAtende() {
        return ativo && usuario.isAtivo();
    }

    public boolean executa(Servico servico) {
        return servicos.stream().anyMatch(s -> s.getId().equals(servico.getId()));
    }

    public Long getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public Barbearia getBarbearia() { return barbearia; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public String getEspecialidade() { return especialidade; }
    public void setEspecialidade(String especialidade) { this.especialidade = especialidade; }
    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
    public Set<Servico> getServicos() { return servicos; }
    public Instant getDataCriacao() { return dataCriacao; }
    public Instant getDataAtualizacao() { return dataAtualizacao; }
}
