package com.barberconnect.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Base dos testes de integração: MySQL 8.4 real (Testcontainers, um único contêiner para toda a
 * execução), Flyway aplicando as migrations, relógio controlável e banco limpo antes de cada teste.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(IntegracaoBase.RelogioConfig.class)
public abstract class IntegracaoBase {

    /** Segunda-feira, 07/01/2030, 09:00 em São Paulo (12:00 UTC). */
    public static final Instant INICIO = Instant.parse("2030-01-07T12:00:00Z");
    public static final LocalDate HOJE = LocalDate.of(2030, 1, 7);
    public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private static final List<String> TABELAS = List.of("agendamentos", "disponibilidades", "barbeiro_servicos",
            "horarios_funcionamento", "barbeiros", "servicos", "barbearias", "usuarios");

    static final MySQLContainer<?> MYSQL = new MySQLContainer<>(DockerImageName.parse("mysql:8.4"))
            .withDatabaseName("barberconnect_teste")
            .withUrlParam("connectionTimeZone", "UTC")
            .withUrlParam("characterEncoding", "UTF-8")
            .withCommand("--character-set-server=utf8mb4", "--collation-server=utf8mb4_0900_ai_ci",
                    "--default-time-zone=+00:00");

    static {
        MYSQL.start();
    }

    @DynamicPropertySource
    static void banco(DynamicPropertyRegistry registro) {
        registro.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registro.add("spring.datasource.username", MYSQL::getUsername);
        registro.add("spring.datasource.password", MYSQL::getPassword);
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class RelogioConfig {
        @Bean
        @Primary
        RelogioDeTeste relogioDeTeste() {
            return new RelogioDeTeste(INICIO, FUSO);
        }
    }

    @Autowired
    protected MockMvc mvc;
    @Autowired
    protected ObjectMapper json;
    @Autowired
    protected RelogioDeTeste relogio;
    @Autowired
    protected Dados dados;
    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void limparBancoEReiniciarRelogio() {
        relogio.definir(INICIO);
        jdbc.execute((ConnectionCallback<Void>) conexao -> {
            try (Statement st = conexao.createStatement()) {
                st.execute("SET FOREIGN_KEY_CHECKS = 0");
                for (String tabela : TABELAS) {
                    st.execute("TRUNCATE TABLE " + tabela);
                }
                st.execute("SET FOREIGN_KEY_CHECKS = 1");
            }
            return null;
        });
    }

    protected String paraJson(Object corpo) throws Exception {
        return json.writeValueAsString(corpo);
    }

    /** Requisição com token e corpo JSON. */
    protected MockHttpServletRequestBuilder comToken(MockHttpServletRequestBuilder requisicao, String token) {
        return requisicao.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
    }

    protected MockHttpServletRequestBuilder comCorpo(MockHttpServletRequestBuilder requisicao, String token,
                                                     Object corpo) throws Exception {
        MockHttpServletRequestBuilder r = requisicao.contentType(MediaType.APPLICATION_JSON).content(paraJson(corpo));
        return token == null ? r : r.header("Authorization", "Bearer " + token);
    }
}
