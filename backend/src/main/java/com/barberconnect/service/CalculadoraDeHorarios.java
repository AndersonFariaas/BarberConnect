package com.barberconnect.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Única fonte de verdade sobre "este horário é válido?" (ADR-03, RN24–RN26). Classe Java pura,
 * sem Spring nem banco: recebe o dia já montado e o instante atual, e é usada tanto para listar
 * horários livres quanto para revalidar a reserva dentro da transação (RN27).
 *
 * <p>As contas são feitas em segundos do dia, para que nenhum horário "dê a volta" na meia-noite.
 */
public final class CalculadoraDeHorarios {

    /** Por que um horário não pode ser reservado. OCUPADO é conflito (409); os demais, regra (422). */
    public enum Motivo {
        DATA_PASSADA("Não é possível agendar em uma data passada."),
        FORA_DO_HORIZONTE("A data está além do limite de dias para agendamento."),
        DIA_FECHADO("A barbearia não funciona neste dia."),
        FOLGA("O barbeiro está de folga neste dia."),
        FORA_DA_GRADE("O horário de início não corresponde à grade de horários da barbearia."),
        FORA_DO_EXPEDIENTE("O atendimento não cabe no horário de funcionamento."),
        NO_INTERVALO("O atendimento coincide com o intervalo da barbearia."),
        ANTECEDENCIA_MINIMA("O horário não respeita a antecedência mínima para agendamento."),
        BLOQUEIO("O barbeiro está indisponível neste horário."),
        OCUPADO("Este horário acabou de ser reservado. Escolha outro.");

        private final String mensagem;

        Motivo(String mensagem) {
            this.mensagem = mensagem;
        }

        public String mensagem() {
            return mensagem;
        }
    }

    /** Faixa [inicio, fim) de um dia. */
    public record Faixa(LocalTime inicio, LocalTime fim) {

        public Faixa {
            Objects.requireNonNull(inicio);
            Objects.requireNonNull(fim);
        }

        /** RN26: A e B se sobrepõem quando A.início &lt; B.fim e B.início &lt; A.fim (encostar não conflita). */
        boolean sobrepoe(int inicioSeg, int fimSeg) {
            return inicio.toSecondOfDay() < fimSeg && inicioSeg < fim.toSecondOfDay();
        }
    }

    /** Expediente do dia; intervalo opcional (ambos nulos ou ambos preenchidos). */
    public record Expediente(LocalTime abertura, LocalTime fechamento, LocalTime intervaloInicio, LocalTime intervaloFim) {

        public Expediente {
            Objects.requireNonNull(abertura);
            Objects.requireNonNull(fechamento);
        }

        boolean temIntervalo() {
            return intervaloInicio != null && intervaloFim != null;
        }
    }

    /**
     * Tudo o que importa sobre um dia do barbeiro.
     *
     * @param expediente nulo quando a barbearia não funciona no dia
     * @param bloqueios  BLOQUEIOs do barbeiro na data
     * @param ocupados   agendamentos que ocupam a agenda (status diferente de CANCELLED)
     */
    public record Dia(LocalDate data, Expediente expediente, boolean folga, List<Faixa> bloqueios, List<Faixa> ocupados) {

        public Dia {
            Objects.requireNonNull(data);
            bloqueios = bloqueios == null ? List.of() : List.copyOf(bloqueios);
            ocupados = ocupados == null ? List.of() : List.copyOf(ocupados);
        }
    }

    private final int passoSegundos;
    private final int antecedenciaMinutos;
    private final int horizonteDias;

    public CalculadoraDeHorarios(int passoMinutos, int antecedenciaMinutos, int horizonteDias) {
        if (passoMinutos <= 0 || antecedenciaMinutos < 0 || horizonteDias <= 0) {
            throw new IllegalArgumentException("Parâmetros de agenda inválidos");
        }
        this.passoSegundos = passoMinutos * 60;
        this.antecedenciaMinutos = antecedenciaMinutos;
        this.horizonteDias = horizonteDias;
    }

    /** Inícios livres para um serviço de {@code duracaoMinutos}, na grade a partir da abertura. */
    public List<LocalTime> horariosLivres(Dia dia, int duracaoMinutos, LocalDateTime agora) {
        List<LocalTime> livres = new ArrayList<>();
        Expediente expediente = dia.expediente();
        if (expediente == null || validarDia(dia, agora).isPresent()) {
            return livres;
        }
        int duracao = duracaoMinutos * 60;
        int fechamento = expediente.fechamento().toSecondOfDay();
        for (int t = expediente.abertura().toSecondOfDay(); t + duracao <= fechamento; t += passoSegundos) {
            LocalTime inicio = LocalTime.ofSecondOfDay(t);
            if (validar(dia, duracaoMinutos, inicio, agora).isEmpty()) {
                livres.add(inicio);
            }
        }
        return livres;
    }

    /** Vazio se o horário pode ser reservado; senão, o primeiro motivo que o impede (RN25). */
    public Optional<Motivo> validar(Dia dia, int duracaoMinutos, LocalTime inicio, LocalDateTime agora) {
        Optional<Motivo> motivoDoDia = validarDia(dia, agora);
        if (motivoDoDia.isPresent()) {
            return motivoDoDia;
        }
        Expediente expediente = dia.expediente();
        int abertura = expediente.abertura().toSecondOfDay();
        int fechamento = expediente.fechamento().toSecondOfDay();
        int inicioSeg = inicio.toSecondOfDay();
        int fimSeg = inicioSeg + duracaoMinutos * 60;

        if (inicioSeg < abertura || fimSeg > fechamento) {
            return Optional.of(Motivo.FORA_DO_EXPEDIENTE);
        }
        if ((inicioSeg - abertura) % passoSegundos != 0) {
            return Optional.of(Motivo.FORA_DA_GRADE);
        }
        if (expediente.temIntervalo()
                && new Faixa(expediente.intervaloInicio(), expediente.intervaloFim()).sobrepoe(inicioSeg, fimSeg)) {
            return Optional.of(Motivo.NO_INTERVALO);
        }
        if (dia.data().equals(agora.toLocalDate())
                && LocalDateTime.of(dia.data(), inicio).isBefore(agora.plusMinutes(antecedenciaMinutos))) {
            return Optional.of(Motivo.ANTECEDENCIA_MINIMA);
        }
        if (dia.bloqueios().stream().anyMatch(b -> b.sobrepoe(inicioSeg, fimSeg))) {
            return Optional.of(Motivo.BLOQUEIO);
        }
        if (dia.ocupados().stream().anyMatch(o -> o.sobrepoe(inicioSeg, fimSeg))) {
            return Optional.of(Motivo.OCUPADO);
        }
        return Optional.empty();
    }

    private Optional<Motivo> validarDia(Dia dia, LocalDateTime agora) {
        LocalDate hoje = agora.toLocalDate();
        if (dia.data().isBefore(hoje)) {
            return Optional.of(Motivo.DATA_PASSADA);
        }
        if (dia.data().isAfter(hoje.plusDays(horizonteDias))) {
            return Optional.of(Motivo.FORA_DO_HORIZONTE);
        }
        if (dia.expediente() == null) {
            return Optional.of(Motivo.DIA_FECHADO);
        }
        if (dia.folga()) {
            return Optional.of(Motivo.FOLGA);
        }
        return Optional.empty();
    }
}
