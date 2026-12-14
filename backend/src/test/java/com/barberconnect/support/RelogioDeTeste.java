package com.barberconnect.support;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.concurrent.atomic.AtomicReference;

/** Relógio controlável: todas as cópias (withZone) compartilham o mesmo instante. */
public final class RelogioDeTeste extends Clock {

    private final AtomicReference<Instant> agora;
    private final ZoneId zona;

    public RelogioDeTeste(Instant inicial, ZoneId zona) {
        this(new AtomicReference<>(inicial), zona);
    }

    private RelogioDeTeste(AtomicReference<Instant> agora, ZoneId zona) {
        this.agora = agora;
        this.zona = zona;
    }

    @Override
    public ZoneId getZone() {
        return zona;
    }

    @Override
    public Clock withZone(ZoneId novaZona) {
        return new RelogioDeTeste(agora, novaZona);
    }

    @Override
    public Instant instant() {
        return agora.get();
    }

    public void definir(Instant instante) {
        agora.set(instante);
    }

    /** Define o "agora" pela hora de parede do fuso do relógio. */
    public void definir(LocalDateTime horaLocal) {
        agora.set(horaLocal.atZone(zona).toInstant());
    }

    public void avancar(Duration duracao) {
        agora.updateAndGet(i -> i.plus(duracao));
    }
}
