package com.barberconnect.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/** Conta de acesso de qualquer perfil. O e-mail é guardado normalizado (RN01). */
@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false, length = 160)
    private String email;

    @Column(name = "senha_hash", nullable = false, length = 100)
    private String senhaHash;

    @Column(length = 20)
    private String telefone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(nullable = false)
    private boolean ativo = true;

    @Column(name = "deve_alterar_senha", nullable = false)
    private boolean deveAlterarSenha;

    /** Última troca de senha (ou senha provisória definida pelo ADMIN): tokens emitidos antes deixam de valer. */
    @Column(name = "senha_alterada_em")
    private Instant senhaAlteradaEm;

    @Column(name = "termos_aceitos_em")
    private Instant termosAceitosEm;

    @CreationTimestamp
    @Column(name = "data_criacao", nullable = false, updatable = false)
    private Instant dataCriacao;

    @UpdateTimestamp
    @Column(name = "data_atualizacao", nullable = false)
    private Instant dataAtualizacao;

    protected Usuario() {
    }

    public Usuario(String nome, String email, String senhaHash, String telefone, Role role) {
        this.nome = nome;
        this.email = email;
        this.senhaHash = senhaHash;
        this.telefone = telefone;
        this.role = role;
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getSenhaHash() { return senhaHash; }
    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone; }
    public Role getRole() { return role; }
    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
    public boolean isDeveAlterarSenha() { return deveAlterarSenha; }
    public void setDeveAlterarSenha(boolean deveAlterarSenha) { this.deveAlterarSenha = deveAlterarSenha; }
    public Instant getTermosAceitosEm() { return termosAceitosEm; }
    public Instant getSenhaAlteradaEm() { return senhaAlteradaEm; }

    /** Grava a nova senha e marca o momento da troca, truncado em segundos como o iat do JWT. */
    public void trocarSenha(String novoHash, Instant agora) {
        this.senhaHash = novoHash;
        this.senhaAlteradaEm = agora.truncatedTo(java.time.temporal.ChronoUnit.SECONDS);
    }

    /** Tokens emitidos antes da última troca de senha não valem mais (ADR-23). */
    public boolean aceitaTokenEmitidoEm(Instant emitidoEm) {
        return senhaAlteradaEm == null || (emitidoEm != null && !emitidoEm.isBefore(senhaAlteradaEm));
    }
    public void setTermosAceitosEm(Instant termosAceitosEm) { this.termosAceitosEm = termosAceitosEm; }
    public Instant getDataCriacao() { return dataCriacao; }
    public Instant getDataAtualizacao() { return dataAtualizacao; }
}
