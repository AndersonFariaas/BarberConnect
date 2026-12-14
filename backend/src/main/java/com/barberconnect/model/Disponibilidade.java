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
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import org.hibernate.annotations.CreationTimestamp;

/**
 * Exceção à disponibilidade padrão do barbeiro (o expediente da barbearia):
 * BLOQUEIO numa faixa de horário ou FOLGA no dia inteiro (RN21–RN23).
 */
@Entity
@Table(name = "disponibilidades")
public class Disponibilidade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "barbeiro_id", nullable = false)
    private Barbeiro barbeiro;

    @Column(nullable = false)
    private LocalDate data;

    @Column(name = "hora_inicio")
    private LocalTime horaInicio;

    @Column(name = "hora_fim")
    private LocalTime horaFim;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoDisponibilidade tipo;

    @Column(length = 255)
    private String motivo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "criado_por_id", nullable = false)
    private Usuario criadoPor;

    @CreationTimestamp
    @Column(name = "data_criacao", nullable = false, updatable = false)
    private Instant dataCriacao;

    protected Disponibilidade() {
    }

    public Disponibilidade(Barbeiro barbeiro, LocalDate data, TipoDisponibilidade tipo,
                           LocalTime horaInicio, LocalTime horaFim, String motivo, Usuario criadoPor) {
        this.barbeiro = barbeiro;
        this.data = data;
        this.tipo = tipo;
        this.horaInicio = horaInicio;
        this.horaFim = horaFim;
        this.motivo = motivo;
        this.criadoPor = criadoPor;
    }

    public Long getId() { return id; }
    public Barbeiro getBarbeiro() { return barbeiro; }
    public LocalDate getData() { return data; }
    public LocalTime getHoraInicio() { return horaInicio; }
    public LocalTime getHoraFim() { return horaFim; }
    public TipoDisponibilidade getTipo() { return tipo; }
    public String getMotivo() { return motivo; }
    public Usuario getCriadoPor() { return criadoPor; }
    public Instant getDataCriacao() { return dataCriacao; }
}
