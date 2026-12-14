package com.barberconnect.integracao;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.barberconnect.support.Dados.Cenario;
import com.barberconnect.support.IntegracaoBase;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** CRUD 4 — serviços (RF24, RN16) e o snapshot de preço/duração (RN29). */
class ServicoIT extends IntegracaoBase {

    private Map<String, Object> servico(Long barbeariaId, String nome, String preco, int duracao) {
        Map<String, Object> corpo = new HashMap<>();
        corpo.put("barbeariaId", barbeariaId);
        corpo.put("nome", nome);
        corpo.put("descricao", "Com toalha quente");
        corpo.put("preco", preco);
        corpo.put("duracaoMinutos", duracao);
        return corpo;
    }

    @Test
    void donoCriaServicoComNomeUnicoNaBarbearia() throws Exception {
        Cenario c = dados.cenario();

        mvc.perform(comCorpo(post("/api/servicos"), c.tokenDono(), servico(c.barbearia().getId(), "Sobrancelha", "15.50", 15)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.preco").value(15.5))
                .andExpect(jsonPath("$.ativo").value(true));
        // a collation ignora maiúsculas e acentos
        mvc.perform(comCorpo(post("/api/servicos"), c.tokenDono(), servico(c.barbearia().getId(), "CORTE MASCULINO", "10.00", 30)))
                .andExpect(status().isConflict());
        mvc.perform(comCorpo(post("/api/servicos"), c.tokenDono(), servico(null, "Sem barbearia", "10.00", 30)))
                .andExpect(status().isBadRequest());
        mvc.perform(comCorpo(post("/api/servicos"), c.tokenDono(), servico(c.barbearia().getId(), "Rápido", "10.00", 7)))
                .andExpect(status().isBadRequest());
        mvc.perform(comCorpo(post("/api/servicos"), c.tokenCliente(), servico(c.barbearia().getId(), "X", "10.00", 30)))
                .andExpect(status().isForbidden());
    }

    @Test
    void listagemPublicaSoMostraAtivosEFiltraPorBarbeiro() throws Exception {
        Cenario c = dados.cenario();
        var pigmentacao = dados.servico(c.barbearia(), "Pigmentação", "80.00", 60);
        String base = "/api/servicos?barbeariaId=" + c.barbearia().getId();

        mvc.perform(get(base)).andExpect(jsonPath("$[*].nome", contains("Barba", "Corte masculino", "Pigmentação")));
        mvc.perform(get(base + "&barbeiroId=" + c.barbeiro().getId()))
                .andExpect(jsonPath("$[*].nome", contains("Barba", "Corte masculino")));

        mvc.perform(delete("/api/servicos/" + pigmentacao.getId()).header("Authorization", "Bearer " + c.tokenDono()))
                .andExpect(status().isNoContent());
        mvc.perform(get(base)).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/servicos/" + pigmentacao.getId())).andExpect(status().isNotFound());
        mvc.perform(get("/api/servicos/" + pigmentacao.getId()).header("Authorization", "Bearer " + c.tokenDono()))
                .andExpect(status().isOk());
        mvc.perform(get(base + "&incluirInativos=true").header("Authorization", "Bearer " + c.tokenDono()))
                .andExpect(jsonPath("$.length()").value(3));
        mvc.perform(get(base + "&incluirInativos=true").header("Authorization", "Bearer " + c.tokenCliente()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/servicos")).andExpect(status().isBadRequest());
    }

    @Test
    void alterarPrecoNaoMudaAgendamentosExistentes() throws Exception {
        Cenario c = dados.cenario();
        var agendamento = dados.agendamento(c.cliente(), c.barbeiro(), c.corte(), HOJE.plusDays(1), "10:00");

        Map<String, Object> corpo = servico(c.barbearia().getId(), "Corte masculino", "70.00", 40);
        corpo.put("ativo", true);
        mvc.perform(comCorpo(put("/api/servicos/" + c.corte().getId()), c.tokenDono(), corpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preco").value(70.0))
                .andExpect(jsonPath("$.duracaoMinutos").value(40));

        mvc.perform(get("/api/agendamentos/" + agendamento.getId()).header("Authorization", "Bearer " + c.tokenCliente()))
                .andExpect(jsonPath("$.preco").value(50.0))
                .andExpect(jsonPath("$.duracaoMinutos").value(30))
                .andExpect(jsonPath("$.horarioFim").value("10:30"));

        mvc.perform(comCorpo(put("/api/servicos/" + c.corte().getId()), c.tokenDono(),
                        servico(c.barbearia().getId(), "barba", "70.00", 40)))
                .andExpect(status().isConflict());
        mvc.perform(comCorpo(put("/api/servicos/" + c.corte().getId()), dados.token(dados.usuario("Outro",
                        com.barberconnect.model.Role.PROPRIETARIO)), corpo))
                .andExpect(status().isForbidden());
    }
}
