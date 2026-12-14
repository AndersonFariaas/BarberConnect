package com.barberconnect.integracao;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.barberconnect.model.Role;
import com.barberconnect.support.Dados.Cenario;
import com.barberconnect.support.IntegracaoBase;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

/** Horários livres, dias do mês, linha do tempo do dia e bloqueios/folgas (RF11, RF18, RF19, RN21–RN25). */
class DisponibilidadeIT extends IntegracaoBase {

    private ResultActions livres(Cenario c, Long servicoId, String data) throws Exception {
        return mvc.perform(get("/api/disponibilidade").param("barbeiroId", c.barbeiro().getId().toString())
                .param("servicoId", servicoId.toString()).param("data", data));
    }

    private ResultActions dias(Cenario c, String mes) throws Exception {
        return mvc.perform(get("/api/disponibilidade/dias").param("barbeiroId", c.barbeiro().getId().toString())
                .param("servicoId", c.corte().getId().toString()).param("mes", mes));
    }

    private Map<String, Object> bloqueio(Cenario c, String tipo, String data, String dataFim, String inicio, String fim) {
        Map<String, Object> corpo = new HashMap<>();
        corpo.put("barbeiroId", c.barbeiro().getId());
        corpo.put("tipo", tipo);
        corpo.put("data", data);
        corpo.put("dataFim", dataFim);
        corpo.put("horaInicio", inicio);
        corpo.put("horaFim", fim);
        corpo.put("motivo", "Curso");
        return corpo;
    }

    @Test
    void horariosLivresDeUmDiaUtil() throws Exception {
        Cenario c = dados.cenario();
        dados.agendamento(c.outroCliente(), c.barbeiro(), c.corte(), HOJE.plusDays(1), "10:00");

        livres(c, c.corte().getId(), "2030-01-08")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.duracaoMinutos").value(30))
                .andExpect(jsonPath("$.preco").value(50.0))
                .andExpect(jsonPath("$.horarios[0]").value("09:00"))
                .andExpect(jsonPath("$.horarios", hasItems("09:30", "10:30", "13:00", "17:30")))
                .andExpect(jsonPath("$.horarios", not(hasItem("09:45"))))
                .andExpect(jsonPath("$.horarios", not(hasItem("10:00"))))
                .andExpect(jsonPath("$.horarios", not(hasItem("12:00"))))
                .andExpect(jsonPath("$.horarios.length()").value(27)); // 30 − 3 que sobrepõem 10:00–10:30
    }

    @Test
    void hojeDomingoEDatasForaDoHorizonte() throws Exception {
        Cenario c = dados.cenario();

        livres(c, c.corte().getId(), "2030-01-07").andExpect(jsonPath("$.horarios[0]").value("09:30"));
        livres(c, c.corte().getId(), "2030-01-13").andExpect(jsonPath("$.horarios.length()").value(0));
        livres(c, c.corte().getId(), "2030-01-06").andExpect(jsonPath("$.horarios.length()").value(0));
        livres(c, c.corte().getId(), "2030-03-09").andExpect(jsonPath("$.horarios.length()").value(0));
        livres(c, c.corte().getId(), "ontem").andExpect(status().isBadRequest());
    }

    @Test
    void servicoEBarbeiroPrecisamEstarDisponiveis() throws Exception {
        Cenario c = dados.cenario();
        var naoExecuta = dados.servico(c.barbearia(), "Pigmentação", "80.00", 60);

        livres(c, naoExecuta.getId(), "2030-01-08")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("SERVICO_INDISPONIVEL"));
        livres(c, 999999L, "2030-01-08").andExpect(status().isNotFound());

        mvc.perform(get("/api/disponibilidade").param("barbeiroId", "999999")
                        .param("servicoId", c.corte().getId().toString()).param("data", "2030-01-08"))
                .andExpect(status().isNotFound());

        var barbeiro = c.barbeiro();
        barbeiro.setAtivo(false);
        dados.salvar(barbeiro);
        livres(c, c.corte().getId(), "2030-01-08").andExpect(status().isNotFound());
    }

    @Test
    void diasDoMesComVaga() throws Exception {
        Cenario c = dados.cenario();
        dados.folga(c.barbeiro(), HOJE.plusDays(8), c.dono()); // terça, 15/01

        dias(c, "2030-01")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mes").value("2030-01"))
                .andExpect(jsonPath("$.dias.length()").value(21))
                .andExpect(jsonPath("$.dias[0]").value("2030-01-07"))
                .andExpect(jsonPath("$.dias", not(hasItem("2030-01-13"))))
                .andExpect(jsonPath("$.dias", not(hasItem("2030-01-15"))));
        dias(c, "2030-03")
                .andExpect(jsonPath("$.dias", contains("2030-03-01", "2030-03-02", "2030-03-04", "2030-03-05",
                        "2030-03-06", "2030-03-07", "2030-03-08")));
        dias(c, "2029-12").andExpect(jsonPath("$.dias.length()").value(0));
    }

    @Test
    void linhaDoTempoDoDia() throws Exception {
        Cenario c = dados.cenario();
        dados.agendamento(c.cliente(), c.barbeiro(), c.corte(), HOJE.plusDays(1), "10:00");
        dados.bloqueio(c.barbeiro(), HOJE.plusDays(1), "14:00", "15:00", c.usuarioBarbeiro());
        dados.folga(c.barbeiro(), HOJE.plusDays(2), c.usuarioBarbeiro());
        String base = "/api/disponibilidade/agenda-dia?barbeiroId=" + c.barbeiro().getId() + "&data=";

        mvc.perform(get(base + "2030-01-08").header("Authorization", "Bearer " + c.tokenBarbeiro()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fechado").value(false))
                .andExpect(jsonPath("$.segmentos[*].tipo", contains("LIVRE", "OCUPADO", "LIVRE", "INTERVALO", "LIVRE",
                        "BLOQUEADO", "LIVRE")))
                .andExpect(jsonPath("$.segmentos[1].inicio").value("10:00"))
                .andExpect(jsonPath("$.segmentos[1].fim").value("10:30"))
                .andExpect(jsonPath("$.segmentos[1].atendimento.clienteNome").value("Carla Cliente"))
                .andExpect(jsonPath("$.segmentos[1].atendimento.servico").value("Corte masculino"))
                .andExpect(jsonPath("$.segmentos[5].motivo").value("Compromisso"));

        mvc.perform(get(base + "2030-01-09").header("Authorization", "Bearer " + c.tokenDono()))
                .andExpect(jsonPath("$.folga").value(true))
                .andExpect(jsonPath("$.segmentos.length()").value(1))
                .andExpect(jsonPath("$.segmentos[0].tipo").value("BLOQUEADO"))
                .andExpect(jsonPath("$.segmentos[0].fim").value("18:00"));

        mvc.perform(get(base + "2030-01-13").header("Authorization", "Bearer " + c.tokenBarbeiro()))
                .andExpect(jsonPath("$.fechado").value(true))
                .andExpect(jsonPath("$.segmentos.length()").value(0));

        mvc.perform(get(base + "2030-01-08").header("Authorization", "Bearer " + c.tokenCliente()))
                .andExpect(status().isForbidden());
    }

    @Test
    void bloqueiosEFolgas() throws Exception {
        Cenario c = dados.cenario();
        dados.agendamento(c.cliente(), c.barbeiro(), c.corte(), HOJE.plusDays(1), "10:00");

        mvc.perform(comCorpo(post("/api/disponibilidade/bloqueios"), c.tokenBarbeiro(),
                        bloqueio(c, "BLOQUEIO", "2030-01-08", null, "14:00", "15:00")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].criadoPor").value("Bruno Barbeiro"))
                .andExpect(jsonPath("$[0].horaInicio").value("14:00"));
        mvc.perform(comCorpo(post("/api/disponibilidade/bloqueios"), c.tokenDono(),
                        bloqueio(c, "FOLGA", "2030-01-09", "2030-01-11", null, null)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[2].data").value("2030-01-11"));

        // conflitos
        mvc.perform(comCorpo(post("/api/disponibilidade/bloqueios"), c.tokenDono(),
                        bloqueio(c, "FOLGA", "2030-01-10", null, null, null)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.datas[0]").value("2030-01-10"));
        mvc.perform(comCorpo(post("/api/disponibilidade/bloqueios"), c.tokenBarbeiro(),
                        bloqueio(c, "BLOQUEIO", "2030-01-08", null, "09:30", "10:15")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.conflitos[0].cliente").value("Carla Cliente"))
                .andExpect(jsonPath("$.conflitos[0].horarioInicio").value("10:00"));

        // validações
        mvc.perform(comCorpo(post("/api/disponibilidade/bloqueios"), c.tokenBarbeiro(),
                        bloqueio(c, "BLOQUEIO", "2030-01-06", null, "10:00", "11:00")))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(comCorpo(post("/api/disponibilidade/bloqueios"), c.tokenBarbeiro(),
                        bloqueio(c, "BLOQUEIO", "2030-01-07", null, "07:00", "08:30")))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(comCorpo(post("/api/disponibilidade/bloqueios"), c.tokenBarbeiro(),
                        bloqueio(c, "FOLGA", "2030-02-01", "2030-03-05", null, null)))
                .andExpect(status().isBadRequest());
        mvc.perform(comCorpo(post("/api/disponibilidade/bloqueios"), c.tokenBarbeiro(),
                        bloqueio(c, "FOLGA", "2030-02-01", "2030-01-31", null, null)))
                .andExpect(status().isBadRequest());
        mvc.perform(comCorpo(post("/api/disponibilidade/bloqueios"), c.tokenBarbeiro(),
                        bloqueio(c, "FOLGA", "2030-02-01", null, "10:00", "11:00")))
                .andExpect(status().isBadRequest());
        mvc.perform(comCorpo(post("/api/disponibilidade/bloqueios"), c.tokenBarbeiro(),
                        bloqueio(c, "BLOQUEIO", "2030-02-01", null, null, null)))
                .andExpect(status().isBadRequest());
        mvc.perform(comCorpo(post("/api/disponibilidade/bloqueios"), c.tokenBarbeiro(),
                        bloqueio(c, "BLOQUEIO", "2030-02-01", null, "11:00", "10:00")))
                .andExpect(status().isBadRequest());
        mvc.perform(comCorpo(post("/api/disponibilidade/bloqueios"), c.tokenCliente(),
                        bloqueio(c, "FOLGA", "2030-02-01", null, null, null)))
                .andExpect(status().isForbidden());

        // listagem, efeito na disponibilidade e remoção
        String lista = "/api/disponibilidade/bloqueios?barbeiroId=" + c.barbeiro().getId();
        String resposta = mvc.perform(get(lista + "&dataInicio=2030-01-01&dataFim=2030-01-31")
                        .header("Authorization", "Bearer " + c.tokenBarbeiro()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andReturn().getResponse().getContentAsString();
        mvc.perform(get(lista).header("Authorization", "Bearer " + c.tokenDono()))
                .andExpect(jsonPath("$.length()").value(4));
        mvc.perform(get(lista + "&dataInicio=2030-01-31&dataFim=2030-01-01").header("Authorization", "Bearer " + c.tokenDono()))
                .andExpect(status().isBadRequest());
        mvc.perform(get(lista + "&dataInicio=2030-01-01&dataFim=2030-12-31").header("Authorization", "Bearer " + c.tokenDono()))
                .andExpect(status().isBadRequest());
        livres(c, c.corte().getId(), "2030-01-09").andExpect(jsonPath("$.horarios.length()").value(0));

        long folgaId = json.readTree(resposta).get(1).get("id").asLong();
        mvc.perform(delete("/api/disponibilidade/bloqueios/" + folgaId).header("Authorization", "Bearer " + c.tokenCliente()))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/disponibilidade/bloqueios/" + folgaId).header("Authorization", "Bearer " + c.tokenBarbeiro()))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/api/disponibilidade/bloqueios/" + folgaId).header("Authorization", "Bearer " + c.tokenBarbeiro()))
                .andExpect(status().isNotFound());
        livres(c, c.corte().getId(), "2030-01-09").andExpect(jsonPath("$.horarios.length()").value(30));
    }

    @Test
    void outroProprietarioNaoGerenciaAgendaAlheia() throws Exception {
        Cenario c = dados.cenario();
        String intruso = dados.token(dados.usuario("Intruso", Role.PROPRIETARIO));

        mvc.perform(comCorpo(post("/api/disponibilidade/bloqueios"), intruso,
                        bloqueio(c, "FOLGA", "2030-02-01", null, null, null)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/disponibilidade/bloqueios?barbeiroId=" + c.barbeiro().getId())
                        .header("Authorization", "Bearer " + intruso))
                .andExpect(status().isForbidden());
    }
}
