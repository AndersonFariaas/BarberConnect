package com.barberconnect.integracao;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.barberconnect.model.HorarioFuncionamento;
import com.barberconnect.repository.HorarioFuncionamentoRepository;
import com.barberconnect.support.Dados.Cenario;
import com.barberconnect.support.IntegracaoBase;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Expediente semanal (RN19, RN20). */
class HorarioFuncionamentoIT extends IntegracaoBase {

    @Autowired
    private HorarioFuncionamentoRepository horarios;

    private Map<String, Object> horario(Long barbeariaId, Integer dia, String abre, String fecha, String ini, String fim,
                                        Boolean ativo) {
        Map<String, Object> corpo = new HashMap<>();
        corpo.put("barbeariaId", barbeariaId);
        corpo.put("diaSemana", dia);
        corpo.put("horaAbertura", abre);
        corpo.put("horaFechamento", fecha);
        corpo.put("intervaloInicio", ini);
        corpo.put("intervaloFim", fim);
        corpo.put("ativo", ativo);
        return corpo;
    }

    private HorarioFuncionamento terca(Cenario c) {
        return horarios.findByBarbeariaIdAndDiaSemana(c.barbearia().getId(), 2).orElseThrow();
    }

    @Test
    void criaDomingoERecusaDiaRepetidoOuIncoerente() throws Exception {
        Cenario c = dados.cenario();

        mvc.perform(comCorpo(post("/api/horarios-funcionamento"), c.tokenDono(),
                        horario(c.barbearia().getId(), 7, "10:00", "14:00", null, null, null)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.diaSemana").value(7))
                .andExpect(jsonPath("$.horaAbertura").value("10:00"))
                .andExpect(jsonPath("$.ativo").value(true));
        mvc.perform(comCorpo(post("/api/horarios-funcionamento"), c.tokenDono(),
                        horario(c.barbearia().getId(), 1, "10:00", "14:00", null, null, true)))
                .andExpect(status().isConflict());
        mvc.perform(comCorpo(post("/api/horarios-funcionamento"), c.tokenDono(),
                        horario(c.barbearia().getId(), 7, "10:00", "14:00", "12:00", "15:00", true)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos[*].campo", hasItem("intervaloFim")));
        mvc.perform(comCorpo(post("/api/horarios-funcionamento"), c.tokenDono(),
                        horario(c.barbearia().getId(), null, "10:00", "14:00", null, null, true)))
                .andExpect(status().isBadRequest());
        mvc.perform(comCorpo(post("/api/horarios-funcionamento"), c.tokenCliente(),
                        horario(c.barbearia().getId(), 7, "10:00", "14:00", null, null, true)))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/horarios-funcionamento?barbeariaId=" + c.barbearia().getId()))
                .andExpect(jsonPath("$.length()").value(7))
                .andExpect(jsonPath("$[1].intervaloInicio").value("12:00"));
    }

    @Test
    void alteracaoQueDeixariaAgendamentosForaDoExpedienteERecusada() throws Exception {
        Cenario c = dados.cenario();
        dados.agendamento(c.cliente(), c.barbeiro(), c.corte(), HOJE.plusDays(1), "17:00"); // terça
        String rota = "/api/horarios-funcionamento/" + terca(c).getId();

        mvc.perform(comCorpo(put(rota), c.tokenDono(), horario(null, null, "09:00", "17:00", "12:00", "13:00", true)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.quantidade").value(1));
        mvc.perform(comCorpo(put(rota), c.tokenDono(), horario(null, null, "09:00", "18:00", "16:30", "17:15", true)))
                .andExpect(status().isConflict());
        mvc.perform(comCorpo(put(rota), c.tokenDono(), horario(null, null, "09:00", "18:00", null, null, false)))
                .andExpect(status().isConflict());

        mvc.perform(comCorpo(put(rota), c.tokenDono(), horario(null, null, "08:00", "19:00", null, null, null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.horaAbertura").value("08:00"))
                .andExpect(jsonPath("$.intervaloInicio").doesNotExist());
        mvc.perform(comCorpo(put("/api/horarios-funcionamento/999999"), c.tokenDono(),
                        horario(null, null, "08:00", "19:00", null, null, null)))
                .andExpect(status().isNotFound());
    }

    @Test
    void desativarDiaSemAgendamentos() throws Exception {
        Cenario c = dados.cenario();
        String rota = "/api/horarios-funcionamento/" + terca(c).getId();

        mvc.perform(comCorpo(put(rota), c.tokenDono(), horario(null, null, "09:00", "18:00", null, null, false)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false));
        mvc.perform(get("/api/disponibilidade?barbeiroId=" + c.barbeiro().getId() + "&servicoId=" + c.corte().getId()
                        + "&data=2030-01-08"))
                .andExpect(jsonPath("$.horarios.length()").value(0));
    }
}
