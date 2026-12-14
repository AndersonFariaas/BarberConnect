package com.barberconnect.integracao;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.barberconnect.support.Dados.Cenario;
import com.barberconnect.support.IntegracaoBase;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** Matriz de autorização (arquitetura.md §7.3): rota, papel e vínculo com o recurso. */
class AutorizacaoIT extends IntegracaoBase {

    @Test
    void rotasPublicasDispensamToken() throws Exception {
        Cenario c = dados.cenario();
        String[] publicas = {
            "/api/barbearias", "/api/barbearias/destaques", "/api/barbearias/filtros",
            "/api/barbearias/" + c.barbearia().getId(),
            "/api/barbeiros?barbeariaId=" + c.barbearia().getId(), "/api/barbeiros/" + c.barbeiro().getId(),
            "/api/servicos?barbeariaId=" + c.barbearia().getId(), "/api/servicos/" + c.corte().getId(),
            "/api/horarios-funcionamento?barbeariaId=" + c.barbearia().getId(),
            "/api/disponibilidade?barbeiroId=" + c.barbeiro().getId() + "&servicoId=" + c.corte().getId() + "&data=2030-01-08",
            "/api/disponibilidade/dias?barbeiroId=" + c.barbeiro().getId() + "&servicoId=" + c.corte().getId() + "&mes=2030-01"
        };
        for (String rota : publicas) {
            mvc.perform(get(rota)).andExpect(status().isOk());
        }
    }

    @Test
    void rotasProtegidasExigemToken() throws Exception {
        Object[][] protegidas = {
            {HttpMethod.GET, "/api/auth/me"}, {HttpMethod.GET, "/api/agendamentos"},
            {HttpMethod.GET, "/api/usuarios"}, {HttpMethod.GET, "/api/barbearias/minhas"},
            {HttpMethod.GET, "/api/dashboard/cliente"}, {HttpMethod.GET, "/api/admin/estatisticas"},
            {HttpMethod.POST, "/api/barbearias"}, {HttpMethod.POST, "/api/agendamentos"},
            {HttpMethod.GET, "/api/disponibilidade/agenda-dia?barbeiroId=1&data=2030-01-08"},
            {HttpMethod.DELETE, "/api/servicos/1"}
        };
        for (Object[] rota : protegidas) {
            mvc.perform(request((HttpMethod) rota[0], (String) rota[1])).andExpect(status().isUnauthorized());
        }
    }

    @Test
    void papelErradoResponde403() throws Exception {
        Cenario c = dados.cenario();
        mvc.perform(get("/api/usuarios").header("Authorization", "Bearer " + c.tokenCliente())).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/estatisticas").header("Authorization", "Bearer " + c.tokenDono())).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/barbearias").header("Authorization", "Bearer " + c.tokenBarbeiro())).andExpect(status().isForbidden());
        mvc.perform(get("/api/barbearias/minhas").header("Authorization", "Bearer " + c.tokenCliente())).andExpect(status().isForbidden());
        mvc.perform(get("/api/dashboard/cliente").header("Authorization", "Bearer " + c.tokenDono())).andExpect(status().isForbidden());
        mvc.perform(get("/api/dashboard/proprietario?barbeariaId=" + c.barbearia().getId())
                .header("Authorization", "Bearer " + c.tokenCliente())).andExpect(status().isForbidden());
        mvc.perform(comCorpo(post("/api/agendamentos"), c.tokenDono(), Map.of("barbeariaId", c.barbearia().getId(),
                        "barbeiroId", c.barbeiro().getId(), "servicoId", c.corte().getId(), "data", "2030-01-08",
                        "horarioInicio", "10:00")))
                .andExpect(status().isForbidden());
    }

    @Test
    void vinculoComORecursoEConferidoNoBackend() throws Exception {
        Cenario c = dados.cenario();
        var outroDono = dados.usuario("Outro Dono", com.barberconnect.model.Role.PROPRIETARIO);
        String tokenOutroDono = dados.token(outroDono);

        mvc.perform(comCorpo(post("/api/servicos"), tokenOutroDono, Map.of("barbeariaId", c.barbearia().getId(),
                        "nome", "Intruso", "preco", "10.00", "duracaoMinutos", 30)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/disponibilidade/agenda-dia?barbeiroId=" + c.barbeiro().getId() + "&data=2030-01-08")
                .header("Authorization", "Bearer " + tokenOutroDono)).andExpect(status().isForbidden());
        mvc.perform(get("/api/disponibilidade/agenda-dia?barbeiroId=" + c.barbeiro().getId() + "&data=2030-01-08")
                .header("Authorization", "Bearer " + c.tokenBarbeiro())).andExpect(status().isOk());
        mvc.perform(get("/api/disponibilidade/agenda-dia?barbeiroId=" + c.barbeiro().getId() + "&data=2030-01-08")
                .header("Authorization", "Bearer " + c.tokenDono())).andExpect(status().isOk());
    }

    @Test
    void corsPermiteApenasAOrigemConfigurada() throws Exception {
        mvc.perform(request(HttpMethod.OPTIONS, "/api/barbearias")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
        mvc.perform(request(HttpMethod.OPTIONS, "/api/barbearias")
                        .header("Origin", "https://site-malicioso.test")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
    }

    @Test
    void documentacaoDesligadaForaDoPerfilDev() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isNotFound());
    }
}
