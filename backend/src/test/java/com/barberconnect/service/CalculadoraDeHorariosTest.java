package com.barberconnect.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.barberconnect.service.CalculadoraDeHorarios.Dia;
import com.barberconnect.service.CalculadoraDeHorarios.Expediente;
import com.barberconnect.service.CalculadoraDeHorarios.Faixa;
import com.barberconnect.service.CalculadoraDeHorarios.Motivo;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Motor de agenda (RN24–RN26): teste puro, sem Spring nem banco. */
class CalculadoraDeHorariosTest {

    private static final LocalDate SEGUNDA = LocalDate.of(2030, 1, 7);
    private static final LocalDate TERCA = SEGUNDA.plusDays(1);
    /** "Agora": segunda, 08:00 (antes da abertura). */
    private static final LocalDateTime AGORA = LocalDateTime.of(SEGUNDA, LocalTime.of(8, 0));
    private static final Expediente EXPEDIENTE = new Expediente(t("09:00"), t("18:00"), t("12:00"), t("13:00"));

    private final CalculadoraDeHorarios calculadora = new CalculadoraDeHorarios(15, 30, 60);

    private static LocalTime t(String hora) {
        return LocalTime.parse(hora);
    }

    private static Dia dia(LocalDate data, List<Faixa> bloqueios, List<Faixa> ocupados) {
        return new Dia(data, EXPEDIENTE, false, bloqueios, ocupados);
    }

    private static Faixa faixa(String inicio, String fim) {
        return new Faixa(t(inicio), t(fim));
    }

    @Nested
    @DisplayName("horários livres")
    class HorariosLivres {

        @Test
        void gradeDe15MinutosAPartirDaAberturaSemCruzarOAlmoco() {
            List<LocalTime> livres = calculadora.horariosLivres(dia(TERCA, null, null), 30, AGORA);

            assertThat(livres).first().isEqualTo(t("09:00"));
            assertThat(livres).contains(t("09:15"), t("11:30"), t("13:00"), t("17:30"));
            assertThat(livres).doesNotContain(t("11:45"), t("12:00"), t("12:45"), t("17:45"));
            // 09:00–11:30 = 11 inícios; 13:00–17:30 = 19 inícios
            assertThat(livres).hasSize(30);
        }

        @Test
        void servicoQueTerminaExatamenteNoFechamentoCabe() {
            assertThat(calculadora.horariosLivres(dia(TERCA, null, null), 60, AGORA))
                    .contains(t("17:00")).doesNotContain(t("17:15"));
        }

        @Test
        void bloqueiosEAgendamentosRemovemHorariosMasIntervalosEncostadosNaoConflitam() {
            Dia dia = dia(TERCA, List.of(faixa("14:00", "15:30")), List.of(faixa("10:00", "10:30")));

            List<LocalTime> livres = calculadora.horariosLivres(dia, 30, AGORA);

            assertThat(livres).contains(t("09:30"), t("10:30"), t("13:30"), t("15:30"));
            assertThat(livres).doesNotContain(t("09:45"), t("10:00"), t("10:15"), t("13:45"), t("14:00"), t("15:15"));
        }

        @Test
        void diaFechadoOuFolgaNaoTemHorarios() {
            assertThat(calculadora.horariosLivres(new Dia(TERCA, null, false, null, null), 30, AGORA)).isEmpty();
            assertThat(calculadora.horariosLivres(new Dia(TERCA, EXPEDIENTE, true, null, null), 30, AGORA)).isEmpty();
        }

        @Test
        void hojeRespeitaAAntecedenciaMinima() {
            LocalDateTime dezEDez = LocalDateTime.of(SEGUNDA, t("10:10"));

            List<LocalTime> livres = calculadora.horariosLivres(dia(SEGUNDA, null, null), 30, dezEDez);

            // 10:10 + 30 min = 10:40 → o primeiro início válido da grade é 10:45
            assertThat(livres).first().isEqualTo(t("10:45"));
        }

        @Test
        void passadoEAlemDoHorizonteNaoTemHorarios() {
            assertThat(calculadora.horariosLivres(dia(SEGUNDA.minusDays(1), null, null), 30, AGORA)).isEmpty();
            assertThat(calculadora.horariosLivres(dia(SEGUNDA.plusDays(61), null, null), 30, AGORA)).isEmpty();
            assertThat(calculadora.horariosLivres(dia(SEGUNDA.plusDays(60), null, null), 30, AGORA)).isNotEmpty();
        }

        @Test
        void expedienteSemIntervalo() {
            Dia dia = new Dia(TERCA, new Expediente(t("08:00"), t("10:00"), null, null), false, null, null);

            assertThat(calculadora.horariosLivres(dia, 60, AGORA))
                    .containsExactly(t("08:00"), t("08:15"), t("08:30"), t("08:45"), t("09:00"));
        }

        @Test
        void expedienteAteOFimDoDiaNaoDaAVoltaNaMeiaNoite() {
            Dia dia = new Dia(TERCA, new Expediente(t("22:00"), t("23:45"), null, null), false, null, null);

            assertThat(calculadora.horariosLivres(dia, 60, AGORA)).containsExactly(t("22:00"), t("22:15"), t("22:30"), t("22:45"));
        }
    }

    @Nested
    @DisplayName("validação de um horário (RN25)")
    class Validacao {

        @ParameterizedTest(name = "{0} com {1} min → {2}")
        @CsvSource({
                "08:45, 30, FORA_DO_EXPEDIENTE",
                "17:45, 30, FORA_DO_EXPEDIENTE",
                "09:10, 30, FORA_DA_GRADE",
                "11:45, 30, NO_INTERVALO",
                "12:30, 30, NO_INTERVALO",
                "14:15, 30, BLOQUEIO",
                "10:15, 30, OCUPADO",
                "09:30, 45, OCUPADO"
        })
        void motivos(String inicio, int duracao, Motivo esperado) {
            Dia dia = dia(TERCA, List.of(faixa("14:00", "15:00")), List.of(faixa("10:00", "10:30")));

            assertThat(calculadora.validar(dia, duracao, t(inicio), AGORA)).contains(esperado);
        }

        @Test
        void horarioValido() {
            assertThat(calculadora.validar(dia(TERCA, null, List.of(faixa("10:00", "10:30"))), 30, t("10:30"), AGORA))
                    .isEmpty();
        }

        @Test
        void motivosDoDia() {
            assertThat(calculadora.validar(dia(SEGUNDA.minusDays(1), null, null), 30, t("10:00"), AGORA))
                    .contains(Motivo.DATA_PASSADA);
            assertThat(calculadora.validar(dia(SEGUNDA.plusDays(61), null, null), 30, t("10:00"), AGORA))
                    .contains(Motivo.FORA_DO_HORIZONTE);
            assertThat(calculadora.validar(new Dia(TERCA, null, false, null, null), 30, t("10:00"), AGORA))
                    .contains(Motivo.DIA_FECHADO);
            assertThat(calculadora.validar(new Dia(TERCA, EXPEDIENTE, true, null, null), 30, t("10:00"), AGORA))
                    .contains(Motivo.FOLGA);
        }

        @Test
        void antecedenciaMinimaNoProprioDia() {
            LocalDateTime agora = LocalDateTime.of(SEGUNDA, t("09:40"));

            assertThat(calculadora.validar(dia(SEGUNDA, null, null), 30, t("10:00"), agora))
                    .contains(Motivo.ANTECEDENCIA_MINIMA);
            assertThat(calculadora.validar(dia(SEGUNDA, null, null), 30, t("10:15"), agora)).isEmpty();
        }

        @Test
        void mensagensEmPortugues() {
            assertThat(Motivo.OCUPADO.mensagem()).isEqualTo("Este horário acabou de ser reservado. Escolha outro.");
            for (Motivo motivo : Motivo.values()) {
                assertThat(motivo.mensagem()).isNotBlank();
            }
        }
    }

    @Test
    void parametrosInvalidosSaoRecusados() {
        assertThatThrownBy(() -> new CalculadoraDeHorarios(0, 30, 60)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CalculadoraDeHorarios(15, -1, 60)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CalculadoraDeHorarios(15, 30, 0)).isInstanceOf(IllegalArgumentException.class);
    }
}
