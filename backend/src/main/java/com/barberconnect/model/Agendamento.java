package com.barberconnect.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

/**
 * Reserva de um horário. Preço e duração são um snapshot do serviço no momento da reserva (RN29).
 * A coluna gerada slot_ocupado (UNIQUE contra reserva dupla) é mantida pelo banco e não é mapeada.
 */
@Entity
@Table(name = "agendamentos")
public class Agendamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Usuario cliente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "barbearia_id", nullable = false)
    private Barbearia barbearia;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "barbeiro_id", nullable = false)
    private Barbeiro barbeiro;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "servico_id", nullable = false)
    private Servico servico;

    @Column(nullable = false)
    private LocalDate data;

    @Column(name = "horario_inicio", nullable = false)
    private LocalTime horarioInicio;

    @Column(name = "horario_fim", nullable = false)
    private LocalTime horarioFim;

    @Column(name = "preco_registrado", nullable = false, precision = 10, scale = 2)
    private BigDecimal precoRegistrado;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    @Column(name = "duracao_registrada", nullable = false)
    private Integer duracaoRegistrada;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusAgendamento status = StatusAgendamento.CONFIRMED;

    @Column(length = 500)
    private String observacao;

    @Enumerated(EnumType.STRING)
    @Column(name = "cancelado_por", length = 20)
    private CanceladoPor canceladoPor;

    @Column(name = "motivo_cancelamento", length = 255)
    private String motivoCancelamento;

    @Column(name = "data_cancelamento")
    private Instant dataCancelamento;

    /** Lock otimista: mudanças concorrentes de status resultam em 409 (RN35). */
    @Version
    @Column(nullable = false)
    private Integer versao;

    @CreationTimestamp
    @Column(name = "data_criacao", nullable = false, updatable = false)
    private Instant dataCriacao;

    @UpdateTimestamp
    @Column(name = "data_atualizacao", nullable = false)
    private Instant dataAtualizacao;

    protected Agendamento() {
    }

    public Agendamento(Usuario cliente, Barbeiro barbeiro, Servico servico, LocalDate data,
                       LocalTime horarioInicio, String observacao) {
        this.cliente = cliente;
        this.barbeiro = barbeiro;
        this.barbearia = barbeiro.getBarbearia();
        this.servico = servico;
        this.data = data;
        this.precoRegistrado = servico.getPreco();
        this.duracaoRegistrada = servico.getDuracaoMinutos();
        this.observacao = observacao;
        remarcar(data, horarioInicio);
    }

    /** Muda data e horário mantendo o snapshot de duração (RN34). */
    public final void remarcar(LocalDate novaData, LocalTime novoInicio) {
        this.data = novaData;
        this.horarioInicio = novoInicio;
        this.horarioFim = novoInicio.plusMinutes(duracaoRegistrada);
    }

    public void cancelar(CanceladoPor por, String motivo, Instant quando) {
        this.status = StatusAgendamento.CANCELLED;
        this.canceladoPor = por;
        this.motivoCancelamento = motivo;
        this.dataCancelamento = quando;
    }

    public LocalDateTime getInicio() {
        return LocalDateTime.of(data, horarioInicio);
    }

    public Long getId() { return id; }
    public Usuario getCliente() { return cliente; }
    public Barbearia getBarbearia() { return barbearia; }
    public Barbeiro getBarbeiro() { return barbeiro; }
    public Servico getServico() { return servico; }
    public LocalDate getData() { return data; }
    public LocalTime getHorarioInicio() { return horarioInicio; }
    public LocalTime getHorarioFim() { return horarioFim; }
    public BigDecimal getPrecoRegistrado() { return precoRegistrado; }
    public Integer getDuracaoRegistrada() { return duracaoRegistrada; }
    public StatusAgendamento getStatus() { return status; }
    public void setStatus(StatusAgendamento status) { this.status = status; }
    public String getObservacao() { return observacao; }
    public void setObservacao(String observacao) { this.observacao = observacao; }
    public CanceladoPor getCanceladoPor() { return canceladoPor; }
    public String getMotivoCancelamento() { return motivoCancelamento; }
    public Instant getDataCancelamento() { return dataCancelamento; }
    public Integer getVersao() { return versao; }
    public Instant getDataCriacao() { return dataCriacao; }
    public Instant getDataAtualizacao() { return dataAtualizacao; }
}
