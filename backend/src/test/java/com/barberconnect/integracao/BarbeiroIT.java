package com.barberconnect.integracao;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.barberconnect.model.Role;
import com.barberconnect.support.Dados;
import com.barberconnect.support.Dados.Cenario;
import com.barberconnect.support.IntegracaoBase;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** CRUD 3 — barbeiros (RN14, RN15, RN17, RN18). */
class BarbeiroIT extends IntegracaoBase {

    private Map<String, Object> novoBarbeiro(Long barbeariaId, String email, List<Long> servicos) {
        Map<String, Object> corpo = new HashMap<>();
        corpo.put("barbeariaId", barbeariaId);
        corpo.put("nome", "Diego Navalha");
        corpo.put("email", email);
        corpo.put("telefone", "11955554444");
        corpo.put("senhaProvisoria", "Provisoria1");
        corpo.put("especialidade", "Degradê");
        corpo.put("servicoIds", servicos);
        return corpo;
    }

    private void login(String email, String senha, int statusEsperado) throws Exception {
        mvc.perform(comCorpo(post("/api/auth/login"), null, Map.of("email", email, "senha", senha)))
                .andExpect(status().is(statusEsperado));
    }

    @Test
    void donoCadastraBarbeiroComSenhaProvisoria() throws Exception {
        Cenario c = dados.cenario();

        mvc.perform(comCorpo(post("/api/barbeiros"), c.tokenDono(),
                        novoBarbeiro(c.barbearia().getId(), "diego@teste.test", List.of(c.corte().getId()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("Diego Navalha"))
                .andExpect(jsonPath("$.proprietario").value(false))
                .andExpect(jsonPath("$.servicos[*].nome", contains("Corte masculino")));

        String resposta = mvc.perform(comCorpo(post("/api/auth/login"), null,
                        Map.of("email", "diego@teste.test", "senha", "Provisoria1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.role").value("BARBEIRO"))
                .andExpect(jsonPath("$.usuario.deveAlterarSenha").value(true))
                .andReturn().getResponse().getContentAsString();
        String token = json.readTree(resposta).get("token").asText();
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.perfisBarbeiro[0].barbeariaId").value(c.barbearia().getId()));
    }

    @Test
    void regrasDoCadastro() throws Exception {
        Cenario c = dados.cenario();
        var outraBarbearia = dados.barbearia(c.dono(), "Filial", "São Paulo", "Pinheiros");
        var servicoDaFilial = dados.servico(outraBarbearia, "Corte infantil", "30.00", 30);

        mvc.perform(comCorpo(post("/api/barbeiros"), c.tokenDono(),
                        novoBarbeiro(c.barbearia().getId(), "x@teste.test", List.of(servicoDaFilial.getId()))))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(comCorpo(post("/api/barbeiros"), c.tokenDono(),
                        novoBarbeiro(c.barbearia().getId(), c.cliente().getEmail(), List.of())))
                .andExpect(status().isConflict());
        Map<String, Object> incompleto = novoBarbeiro(c.barbearia().getId(), null, List.of());
        incompleto.remove("senhaProvisoria");
        mvc.perform(comCorpo(post("/api/barbeiros"), c.tokenDono(), incompleto))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.length()").value(2));
        mvc.perform(comCorpo(post("/api/barbeiros"), c.tokenCliente(),
                        novoBarbeiro(c.barbearia().getId(), "y@teste.test", List.of())))
                .andExpect(status().isForbidden());
    }

    @Test
    void proprietarioTambemAtende() throws Exception {
        Cenario c = dados.cenario();
        Map<String, Object> corpo = Map.of("barbeariaId", c.barbearia().getId(), "vincularProprietario", true,
                "servicoIds", List.of(c.barba().getId()));

        mvc.perform(comCorpo(post("/api/barbeiros"), c.tokenDono(), corpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.proprietario").value(true))
                .andExpect(jsonPath("$.nome").value("Dona Teste"));
        mvc.perform(comCorpo(post("/api/barbeiros"), c.tokenDono(), corpo)).andExpect(status().isConflict());
        mvc.perform(get("/api/barbeiros?barbeariaId=" + c.barbearia().getId()))
                .andExpect(jsonPath("$[*].nome", contains("Bruno Barbeiro", "Dona Teste")));
    }

    @Test
    void edicaoPeloDonoEPeloProprioBarbeiro() throws Exception {
        Cenario c = dados.cenario();
        String rota = "/api/barbeiros/" + c.barbeiro().getId();

        mvc.perform(comCorpo(put(rota), c.tokenBarbeiro(), Map.of("descricao", "Especialista em navalha", "especialidade", "Barba")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.descricao").value("Especialista em navalha"));
        mvc.perform(comCorpo(put(rota), c.tokenBarbeiro(), Map.of("servicoIds", List.of(c.corte().getId()))))
                .andExpect(status().isForbidden());
        mvc.perform(comCorpo(put(rota), c.tokenCliente(), Map.of("descricao", "invasão"))).andExpect(status().isForbidden());
        mvc.perform(comCorpo(put(rota), c.tokenDono(), Map.of("servicoIds", List.of(c.corte().getId()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.servicos[*].nome", contains("Corte masculino")));
    }

    @Test
    void desativarRecusaComFuturosEDesligaOLoginDoBarbeiro() throws Exception {
        Cenario c = dados.cenario();
        var agendamento = dados.agendamento(c.cliente(), c.barbeiro(), c.corte(), HOJE.plusDays(1), "10:00");
        String rota = "/api/barbeiros/" + c.barbeiro().getId();

        mvc.perform(delete(rota).header("Authorization", "Bearer " + c.tokenDono()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.quantidade").value(1));

        agendamento.cancelar(com.barberconnect.model.CanceladoPor.CLIENTE, null, INICIO);
        dados.salvar(agendamento);
        mvc.perform(delete(rota).header("Authorization", "Bearer " + c.tokenDono())).andExpect(status().isNoContent());

        login(c.usuarioBarbeiro().getEmail(), Dados.SENHA, 401);
        mvc.perform(get(rota)).andExpect(status().isNotFound());
        mvc.perform(get(rota).header("Authorization", "Bearer " + c.tokenDono()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.ativo").value(false));
        mvc.perform(get("/api/barbeiros?barbeariaId=" + c.barbearia().getId()))
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/barbeiros?barbeariaId=" + c.barbearia().getId() + "&incluirInativos=true")
                        .header("Authorization", "Bearer " + c.tokenDono()))
                .andExpect(jsonPath("$.length()").value(1));

        mvc.perform(comCorpo(put(rota), c.tokenDono(), Map.of("ativo", true))).andExpect(status().isOk());
        login(c.usuarioBarbeiro().getEmail(), Dados.SENHA, 200);
    }

    @Test
    void donoQueAtendeDesativaSoOPerfilDeBarbeiro() throws Exception {
        Cenario c = dados.cenario();
        var perfil = dados.barbeiro(c.dono(), c.barbearia(), c.corte());

        mvc.perform(delete("/api/barbeiros/" + perfil.getId()).header("Authorization", "Bearer " + c.tokenDono()))
                .andExpect(status().isNoContent());
        login(c.dono().getEmail(), Dados.SENHA, 200);
        mvc.perform(get("/api/barbeiros/" + perfil.getId())).andExpect(status().isNotFound());
        mvc.perform(get("/api/barbeiros/999999")).andExpect(status().isNotFound());
        mvc.perform(get("/api/barbeiros?barbeariaId=999999")).andExpect(status().isNotFound());
    }

    @Test
    void barbeiroDeOutraRolePodeSerVistoPeloAdmin() throws Exception {
        Cenario c = dados.cenario();
        var usuario = dados.usuario("Inativo", Role.BARBEIRO);
        usuario.setAtivo(false);
        dados.salvar(usuario);
        var perfil = dados.barbeiro(usuario, c.barbearia(), c.corte());

        mvc.perform(get("/api/barbeiros/" + perfil.getId()).header("Authorization", "Bearer " + c.tokenAdmin()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.ativo").value(false));
    }
}
