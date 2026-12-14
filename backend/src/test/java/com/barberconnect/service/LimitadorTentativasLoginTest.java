package com.barberconnect.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.barberconnect.config.SegurancaProperties;
import com.barberconnect.exception.MuitasTentativasException;
import com.barberconnect.support.RelogioDeTeste;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;

/** RN08: 5 falhas por e-mail + IP em 15 minutos → 429; cadastros limitados por IP. */
class LimitadorTentativasLoginTest {

    private final RelogioDeTeste relogio = new RelogioDeTeste(Instant.parse("2030-01-07T12:00:00Z"),
            ZoneId.of("America/Sao_Paulo"));
    private final LimitadorTentativasLogin limitador = new LimitadorTentativasLogin(
            new SegurancaProperties(4, new SegurancaProperties.Limite(5, 15), new SegurancaProperties.Limite(3, 15),
                    List.of("http://localhost:5173")), relogio);

    @Test
    void bloqueiaNaSextaTentativaEInformaQuandoTentarDeNovo() {
        for (int i = 0; i < 5; i++) {
            limitador.verificarLogin("Ana@Teste.test", "10.0.0.1");
            limitador.registrarFalhaLogin("ana@teste.test ", "10.0.0.1");
        }

        assertThatThrownBy(() -> limitador.verificarLogin("ana@teste.test", "10.0.0.1"))
                .isInstanceOfSatisfying(MuitasTentativasException.class,
                        e -> assertThat(e.getSegundosParaNovaTentativa()).isEqualTo(15 * 60));
    }

    @Test
    void contadorEPorEmailEIpELiberaDepoisDaJanela() {
        for (int i = 0; i < 5; i++) {
            limitador.registrarFalhaLogin("ana@teste.test", "10.0.0.1");
        }

        assertThatCode(() -> limitador.verificarLogin("ana@teste.test", "10.0.0.2")).doesNotThrowAnyException();
        assertThatCode(() -> limitador.verificarLogin("bia@teste.test", "10.0.0.1")).doesNotThrowAnyException();

        relogio.avancar(Duration.ofMinutes(15));
        assertThatCode(() -> limitador.verificarLogin("ana@teste.test", "10.0.0.1")).doesNotThrowAnyException();
    }

    @Test
    void loginBemSucedidoZeraAsFalhas() {
        for (int i = 0; i < 4; i++) {
            limitador.registrarFalhaLogin("ana@teste.test", "10.0.0.1");
        }
        limitador.limparLogin("ana@teste.test", "10.0.0.1");
        limitador.registrarFalhaLogin("ana@teste.test", "10.0.0.1");

        assertThatCode(() -> limitador.verificarLogin("ana@teste.test", "10.0.0.1")).doesNotThrowAnyException();
    }

    @Test
    void cadastrosPorIp() {
        limitador.registrarCadastro("10.0.0.9");
        limitador.registrarCadastro("10.0.0.9");
        limitador.registrarCadastro("10.0.0.9");

        assertThatThrownBy(() -> limitador.registrarCadastro("10.0.0.9")).isInstanceOf(MuitasTentativasException.class);
        assertThatCode(() -> limitador.registrarCadastro("10.0.0.10")).doesNotThrowAnyException();
    }

    @Test
    void limpezaApagaChavesExpiradasSemPerderAsQueAindaContam() {
        // 1.000 e-mails inventados, uma falha cada (quem tenta encher a memória)
        for (int i = 0; i < 1000; i++) {
            limitador.registrarFalhaLogin("inventado" + i + "@teste.test", "10.0.0.9");
        }
        limitador.registrarCadastro("10.0.0.9");
        relogio.avancar(Duration.ofMinutes(10));
        for (int i = 0; i < 5; i++) {
            limitador.registrarFalhaLogin("ana@teste.test", "10.0.0.1");
        }
        assertThat(limitador.chavesEmMemoria()).isEqualTo(1002);

        relogio.avancar(Duration.ofMinutes(6)); // as 1.000 falhas e o cadastro saíram da janela de 15 min
        limitador.descartarExpiradas();

        assertThat(limitador.chavesEmMemoria()).isEqualTo(1);
        assertThatThrownBy(() -> limitador.verificarLogin("ana@teste.test", "10.0.0.1"))
                .isInstanceOf(MuitasTentativasException.class);
    }
}
