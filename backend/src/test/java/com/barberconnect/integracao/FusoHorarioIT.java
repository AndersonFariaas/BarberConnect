package com.barberconnect.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.barberconnect.support.Dados.Cenario;
import com.barberconnect.support.IntegracaoBase;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Confere o que fica gravado de fato no MySQL (ADR-06): data e hora da agenda são hora de parede,
 * gravadas sem conversão; carimbos de auditoria ficam em UTC. Os outros testes passam pela API nos
 * dois sentidos e não enxergariam uma conversão simétrica errada — os dados gravados por SQL (seed,
 * scripts, relatórios) enxergariam. Os testes de integração rodam com a JVM em America/Sao_Paulo (pom).
 */
class FusoHorarioIT extends IntegracaoBase {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void horaDoExpedienteEGravadaComoHoraDeParede() throws Exception {
        Cenario c = dados.cenario();
        Long id = jdbc.queryForObject("SELECT id FROM horarios_funcionamento WHERE barbearia_id = ? AND dia_semana = 2",
                Long.class, c.barbearia().getId());

        mvc.perform(comCorpo(put("/api/horarios-funcionamento/" + id), c.tokenDono(), Map.of(
                        "horaAbertura", "08:00", "horaFechamento", "22:30",
                        "intervaloInicio", "12:00", "intervaloFim", "13:00", "ativo", true)))
                .andExpect(status().isOk());

        assertThat(jdbc.queryForObject("SELECT CONCAT(TIME_FORMAT(hora_abertura, '%H:%i'), '-',"
                + " TIME_FORMAT(hora_fechamento, '%H:%i')) FROM horarios_funcionamento WHERE id = ?", String.class, id))
                .isEqualTo("08:00-22:30");
    }

    @Test
    void horaGravadaPorSqlApareceIgualNaApi() throws Exception {
        Cenario c = dados.cenario();
        jdbc.update("UPDATE horarios_funcionamento SET hora_abertura = '07:30:00' WHERE barbearia_id = ? AND dia_semana = 2",
                c.barbearia().getId());

        mvc.perform(get("/api/horarios-funcionamento?barbeariaId=" + c.barbearia().getId()))
                .andExpect(jsonPath("$[1].diaSemana").value(2))
                .andExpect(jsonPath("$[1].horaAbertura").value("07:30"));
        mvc.perform(get("/api/disponibilidade").param("barbeiroId", c.barbeiro().getId().toString())
                        .param("servicoId", c.corte().getId().toString()).param("data", "2030-01-08"))
                .andExpect(jsonPath("$.horarios[0]").value("07:30"));
    }

    @Test
    void agendamentoGuardaDataEHoraLocaisECarimboEmUtc() throws Exception {
        Cenario c = dados.cenario();
        String resposta = mvc.perform(comCorpo(post("/api/agendamentos"), c.tokenCliente(), Map.of(
                        "barbeariaId", c.barbearia().getId(), "barbeiroId", c.barbeiro().getId(),
                        "servicoId", c.corte().getId(), "data", "2030-01-08", "horarioInicio", "17:30")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(resposta).get("id").asLong();
        // INICIO = 2030-01-07T12:00:00Z (09:00 em São Paulo)
        mvc.perform(comCorpo(patch("/api/agendamentos/" + id + "/cancelar"), c.tokenCliente(), Map.of()))
                .andExpect(status().isOk());

        assertThat(jdbc.queryForObject("SELECT CONCAT(DATE_FORMAT(data, '%Y-%m-%d'), ' ', TIME_FORMAT(horario_inicio, '%H:%i'),"
                + " '-', TIME_FORMAT(horario_fim, '%H:%i'), ' | ', DATE_FORMAT(data_cancelamento, '%Y-%m-%d %H:%i'))"
                + " FROM agendamentos WHERE id = ?", String.class, id))
                .isEqualTo("2030-01-08 17:30-18:00 | 2030-01-07 12:00");
    }
}
