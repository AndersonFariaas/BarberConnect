package com.barberconnect.validation;

import static org.assertj.core.api.Assertions.assertThat;

import com.barberconnect.dto.auth.RegisterRequest;
import com.barberconnect.dto.barbearia.BarbeariaRequest;
import com.barberconnect.dto.horario.HorarioRequest;
import com.barberconnect.dto.servico.ServicoRequest;
import com.barberconnect.model.Role;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Validações de entrada (RN02, RN13, RN16, RN19) e normalizações. */
class ValidacoesTest {

    private static final ValidatorFactory FABRICA = Validation.buildDefaultValidatorFactory();
    private static final Validator VALIDADOR = FABRICA.getValidator();

    @AfterAll
    static void fechar() {
        FABRICA.close();
    }

    private static Set<String> camposInvalidos(Object objeto) {
        Set<ConstraintViolation<Object>> violacoes = VALIDADOR.validate(objeto);
        return violacoes.stream().map(v -> v.getPropertyPath().toString()).collect(Collectors.toSet());
    }

    private static RegisterRequest cadastro(String telefone, String senha, boolean maior, boolean termos) {
        return new RegisterRequest("Ana", "ana@teste.test", telefone, senha, Role.CLIENTE, maior, termos);
    }

    @Test
    void cadastroValido() {
        assertThat(camposInvalidos(cadastro("(11) 98765-4321", "Senha123", true, true))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"curta1", "somenteletras", "12345678", "senha com acentuação é ótima mas sem número"})
    void senhasFracasSaoRecusadas(String senha) {
        assertThat(camposInvalidos(cadastro("11987654321", senha, true, true))).containsExactly("senha");
    }

    @Test
    void senhaAcimaDe72BytesERecusadaMesmoComMenosDe72Caracteres() {
        String senha = "ã".repeat(36) + "a1"; // 38 caracteres, 74 bytes em UTF-8
        assertThat(camposInvalidos(cadastro("11987654321", senha, true, true))).containsExactly("senha");
    }

    @Test
    void maioridadeETermosSaoObrigatorios() {
        assertThat(camposInvalidos(cadastro("11987654321", "Senha123", false, false)))
                .containsExactlyInAnyOrder("maiorDeIdade", "aceiteTermos");
    }

    @ParameterizedTest
    @ValueSource(strings = {"119876543", "119876543210", "11 9876x4321", "abc"})
    void telefonesInvalidos(String telefone) {
        assertThat(camposInvalidos(cadastro(telefone, "Senha123", true, true))).containsExactly("telefone");
    }

    @Test
    void enderecoDaBarbearia() {
        BarbeariaRequest valida = new BarbeariaRequest("Navalha", null, "1133334444", null, "Rua A", "10", null,
                "Centro", "São Paulo", "sp", "01001-000");
        BarbeariaRequest invalida = new BarbeariaRequest("Navalha", null, "1133334444", "não é e-mail", "Rua A", "10",
                null, "Centro", "São Paulo", "XX", "0100-000");

        assertThat(camposInvalidos(valida)).isEmpty();
        assertThat(camposInvalidos(invalida)).containsExactlyInAnyOrder("email", "estado", "cep");
    }

    @ParameterizedTest
    @ValueSource(ints = {5, 9, 12, 245})
    void duracaoDeServicoForaDaRegra(int duracao) {
        ServicoRequest r = new ServicoRequest(1L, "Corte", null, new BigDecimal("10.00"), duracao, null);
        assertThat(camposInvalidos(r)).containsExactly("duracaoMinutos");
    }

    @Test
    void servicoValidoEPrecoNegativo() {
        assertThat(camposInvalidos(new ServicoRequest(1L, "Corte", null, BigDecimal.ZERO, 240, true))).isEmpty();
        assertThat(camposInvalidos(new ServicoRequest(1L, "Corte", null, new BigDecimal("-0.01"), 30, true)))
                .containsExactly("preco");
    }

    private static HorarioRequest horario(String abre, String fecha, String iniIntervalo, String fimIntervalo) {
        return new HorarioRequest(1L, 1, LocalTime.parse(abre), LocalTime.parse(fecha),
                iniIntervalo == null ? null : LocalTime.parse(iniIntervalo),
                fimIntervalo == null ? null : LocalTime.parse(fimIntervalo), true);
    }

    @Test
    void horarioDeFuncionamentoCoerente() {
        assertThat(camposInvalidos(horario("09:00", "18:00", "12:00", "13:00"))).isEmpty();
        assertThat(camposInvalidos(horario("09:00", "18:00", null, null))).isEmpty();
        assertThat(camposInvalidos(horario("18:00", "09:00", null, null))).containsExactly("horaFechamento");
        assertThat(camposInvalidos(horario("09:00", "18:00", "12:00", null))).containsExactly("intervaloFim");
        assertThat(camposInvalidos(horario("09:00", "18:00", null, "13:00"))).containsExactly("intervaloInicio");
        assertThat(camposInvalidos(horario("09:00", "18:00", "08:00", "10:00"))).containsExactly("intervaloInicio");
        assertThat(camposInvalidos(horario("09:00", "18:00", "13:00", "12:00"))).containsExactly("intervaloFim");
        assertThat(camposInvalidos(horario("09:00", "18:00", "17:00", "18:00"))).containsExactly("intervaloFim");
    }

    @Test
    void normalizacao() {
        assertThat(Normalizacao.email("  Ana@Teste.TEST ")).isEqualTo("ana@teste.test");
        assertThat(Normalizacao.email(null)).isNull();
        assertThat(Normalizacao.telefone("(11) 98765-4321")).isEqualTo("11987654321");
        assertThat(Normalizacao.telefone("  ")).isNull();
        assertThat(Normalizacao.digitos("01001-000")).isEqualTo("01001000");
        assertThat(Normalizacao.uf(" sp ")).isEqualTo("SP");
        assertThat(Normalizacao.texto("   ")).isNull();
        assertThat(Normalizacao.texto("  Olá  ")).isEqualTo("Olá");
    }
}
