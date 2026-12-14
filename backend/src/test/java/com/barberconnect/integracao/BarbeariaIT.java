package com.barberconnect.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.barberconnect.model.Barbearia;
import com.barberconnect.model.CanceladoPor;
import com.barberconnect.model.Role;
import com.barberconnect.model.StatusAgendamento;
import com.barberconnect.model.StatusBarbearia;
import com.barberconnect.model.Usuario;
import com.barberconnect.repository.AgendamentoRepository;
import com.barberconnect.support.Dados.Cenario;
import com.barberconnect.support.IntegracaoBase;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;

/** CRUD 2 — barbearias: vitrine pública, gestão pelo dono, status (RN09–RN13) e imagem. */
class BarbeariaIT extends IntegracaoBase {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 13};

    @Autowired
    private AgendamentoRepository agendamentos;

    private Map<String, Object> barbearia(String nome) {
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("nome", nome);
        corpo.put("descricao", "Cortes clássicos");
        corpo.put("telefone", "(11) 3333-4444");
        corpo.put("email", "Contato@Navalha.test");
        corpo.put("endereco", "Rua Augusta");
        corpo.put("numero", "500");
        corpo.put("bairro", "Consolação");
        corpo.put("cidade", "São Paulo");
        corpo.put("estado", "sp");
        corpo.put("cep", "01305-000");
        return corpo;
    }

    @Test
    void proprietarioCriaBarbeariaQueAindaNaoEAgendavel() throws Exception {
        Usuario dono = dados.usuario("Paula Dona", Role.PROPRIETARIO);
        String token = dados.token(dono);

        mvc.perform(comCorpo(post("/api/barbearias"), token, barbearia("Navalha Nova")))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("http://localhost/api/barbearias/")))
                .andExpect(jsonPath("$.status").value("ATIVA"))
                .andExpect(jsonPath("$.agendavel").value(false))
                .andExpect(jsonPath("$.motivoIndisponibilidade").exists())
                .andExpect(jsonPath("$.endereco.estado").value("SP"))
                .andExpect(jsonPath("$.endereco.cep").value("01305000"))
                .andExpect(jsonPath("$.email").value("contato@navalha.test"));

        mvc.perform(get("/api/barbearias/minhas").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nome").value("Navalha Nova"));

        mvc.perform(comCorpo(post("/api/barbearias"), dados.token(dados.usuario("Cid", Role.CLIENTE)), barbearia("X")))
                .andExpect(status().isForbidden());
        Map<String, Object> invalida = barbearia("");
        invalida.put("estado", "XX");
        mvc.perform(comCorpo(post("/api/barbearias"), token, invalida))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos[*].campo", hasItem("estado")))
                .andExpect(jsonPath("$.campos[*].campo", hasItem("nome")));
    }

    @Test
    void vitrinePesquisaPorCidadeBairroNomeEServicoSoComBarbeariasAtivas() throws Exception {
        Cenario c = dados.cenario();
        Usuario outroDono = dados.usuario("Rui Dono", Role.PROPRIETARIO);
        Barbearia rio = dados.barbearia(outroDono, "Corte Carioca", "Rio de Janeiro", "Copacabana");
        Barbearia inativa = dados.barbearia(outroDono, "Fechada", "São Paulo", "Centro");
        inativa.setStatus(StatusBarbearia.INATIVA);
        dados.salvar(inativa);

        mvc.perform(get("/api/barbearias"))
                .andExpect(jsonPath("$.totalElementos").value(2))
                .andExpect(jsonPath("$.conteudo[*].nome", contains("Corte Carioca", "Navalha de Teste")));
        mvc.perform(get("/api/barbearias").param("cidade", "São Paulo"))
                .andExpect(jsonPath("$.conteudo[*].nome", contains("Navalha de Teste")))
                .andExpect(jsonPath("$.conteudo[0].agendavel").value(true))
                .andExpect(jsonPath("$.conteudo[0].servicos", hasItem("Barba")))
                .andExpect(jsonPath("$.conteudo[0].barbeiros", contains("Bruno Barbeiro")))
                .andExpect(jsonPath("$.conteudo[0].horarios.length()").value(6));
        mvc.perform(get("/api/barbearias").param("servico", "barba"))
                .andExpect(jsonPath("$.totalElementos").value(1));
        mvc.perform(get("/api/barbearias").param("nome", "carioca").param("bairro", "Copacabana"))
                .andExpect(jsonPath("$.conteudo[0].id").value(rio.getId()))
                .andExpect(jsonPath("$.conteudo[0].agendavel").value(false));
        mvc.perform(get("/api/barbearias").param("sort", "status"))
                .andExpect(status().isBadRequest());

        mvc.perform(get("/api/barbearias/destaques"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(c.barbearia().getId()));
        mvc.perform(get("/api/barbearias/filtros"))
                .andExpect(jsonPath("$.cidades", contains("Rio de Janeiro", "São Paulo")))
                .andExpect(jsonPath("$.bairros[*].bairro", hasItem("Copacabana")))
                .andExpect(jsonPath("$.servicos", contains("Barba", "Corte masculino")));

        mvc.perform(get("/api/barbearias/" + inativa.getId())).andExpect(status().isNotFound());
        mvc.perform(get("/api/barbearias/" + inativa.getId()).header("Authorization", "Bearer " + dados.token(outroDono)))
                .andExpect(status().isOk());
        mvc.perform(get("/api/barbearias/" + inativa.getId()).header("Authorization", "Bearer " + c.tokenAdmin()))
                .andExpect(status().isOk());
    }

    @Test
    void detalheMostraServicosBarbeirosEHorarios() throws Exception {
        Cenario c = dados.cenario();

        mvc.perform(get("/api/barbearias/" + c.barbearia().getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.agendavel").value(true))
                .andExpect(jsonPath("$.motivoIndisponibilidade").doesNotExist())
                .andExpect(jsonPath("$.servicos[*].nome", contains("Barba", "Corte masculino")))
                .andExpect(jsonPath("$.barbeiros[0].nome").value("Bruno Barbeiro"))
                .andExpect(jsonPath("$.horarios[0].horaAbertura").value("09:00"));
    }

    @Test
    void edicaoSoPeloDonoOuAdmin() throws Exception {
        Cenario c = dados.cenario();
        String intruso = dados.token(dados.usuario("Intruso", Role.PROPRIETARIO));

        mvc.perform(comCorpo(put("/api/barbearias/" + c.barbearia().getId()), intruso, barbearia("Tomada")))
                .andExpect(status().isForbidden());
        mvc.perform(comCorpo(put("/api/barbearias/" + c.barbearia().getId()), c.tokenDono(), barbearia("Navalha Renovada")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Navalha Renovada"));
        mvc.perform(comCorpo(put("/api/barbearias/" + c.barbearia().getId()), c.tokenAdmin(), barbearia("Moderada")))
                .andExpect(status().isOk());
        mvc.perform(comCorpo(put("/api/barbearias/999999"), c.tokenDono(), barbearia("Nada")))
                .andExpect(status().isNotFound());
    }

    @Test
    void inativarRecusaComAgendamentosFuturosEReativarPeloStatus() throws Exception {
        Cenario c = dados.cenario();
        var agendamento = dados.agendamento(c.cliente(), c.barbeiro(), c.corte(), HOJE.plusDays(1), "10:00");

        mvc.perform(delete("/api/barbearias/" + c.barbearia().getId()).header("Authorization", "Bearer " + c.tokenDono()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.quantidade").value(1));

        agendamento.cancelar(CanceladoPor.CLIENTE, null, INICIO);
        dados.salvar(agendamento);
        mvc.perform(delete("/api/barbearias/" + c.barbearia().getId()).header("Authorization", "Bearer " + c.tokenAdmin()))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/barbearias/" + c.barbearia().getId()).header("Authorization", "Bearer " + c.tokenDono()))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/barbearias/" + c.barbearia().getId())).andExpect(status().isNotFound());

        mvc.perform(comCorpo(patch("/api/barbearias/" + c.barbearia().getId() + "/status"), c.tokenDono(),
                        Map.of("status", "ATIVA")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ATIVA"));
        mvc.perform(comCorpo(patch("/api/barbearias/" + c.barbearia().getId() + "/status"), c.tokenDono(),
                        Map.of("status", "SUSPENSA")))
                .andExpect(status().isForbidden());
    }

    @Test
    void suspensaoPeloAdminCancelaFuturosETravaODono() throws Exception {
        Cenario c = dados.cenario();
        var futuro = dados.agendamento(c.cliente(), c.barbeiro(), c.corte(), HOJE.plusDays(3), "11:00");
        String rota = "/api/barbearias/" + c.barbearia().getId() + "/status";

        mvc.perform(comCorpo(patch(rota), c.tokenAdmin(), Map.of("status", "SUSPENSA")))
                .andExpect(status().isBadRequest());
        mvc.perform(comCorpo(patch(rota), c.tokenAdmin(), Map.of("status", "INATIVA", "motivo", "x")))
                .andExpect(status().isBadRequest());
        mvc.perform(comCorpo(patch(rota), c.tokenAdmin(), Map.of("status", "SUSPENSA", "motivo", "Denúncias")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUSPENSA"))
                .andExpect(jsonPath("$.agendavel").value(false));

        var cancelado = agendamentos.findById(futuro.getId()).orElseThrow();
        assertThat(cancelado.getStatus()).isEqualTo(StatusAgendamento.CANCELLED);
        assertThat(cancelado.getCanceladoPor()).isEqualTo(CanceladoPor.SISTEMA);
        assertThat(cancelado.getMotivoCancelamento()).isEqualTo("Estabelecimento suspenso.");

        mvc.perform(comCorpo(patch(rota), c.tokenDono(), Map.of("status", "ATIVA"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/barbearias?status=SUSPENSA").header("Authorization", "Bearer " + c.tokenAdmin()))
                .andExpect(jsonPath("$.totalElementos").value(1))
                .andExpect(jsonPath("$.conteudo[0].proprietarioEmail").value(c.dono().getEmail()));
        mvc.perform(comCorpo(patch(rota), c.tokenAdmin(), Map.of("status", "ATIVA"))).andExpect(status().isOk());
    }

    @Test
    void uploadDeImagemValidaOConteudoEServeOArquivo() throws Exception {
        Cenario c = dados.cenario();
        String rota = "/api/barbearias/" + c.barbearia().getId() + "/imagem";

        String resposta = mvc.perform(multipart(rota).file(new MockMultipartFile("arquivo", "foto.png", "image/png", PNG))
                        .header("Authorization", "Bearer " + c.tokenDono()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imagem", startsWith("/uploads/barbearias/")))
                .andReturn().getResponse().getContentAsString();
        String url = json.readTree(resposta).get("imagem").asText();

        mvc.perform(get(url)).andExpect(status().isOk()).andExpect(content().bytes(PNG));

        mvc.perform(multipart(rota).file(new MockMultipartFile("arquivo", "x.svg", "image/svg+xml", "<svg/>".getBytes()))
                        .header("Authorization", "Bearer " + c.tokenDono()))
                .andExpect(status().isBadRequest());
        mvc.perform(multipart(rota).file(new MockMultipartFile("arquivo", "foto.png", "image/png", PNG))
                        .header("Authorization", "Bearer " + c.tokenCliente()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/uploads/barbearias/nao-existe.png")).andExpect(status().isNotFound());
        mvc.perform(get("/api/barbearias/" + c.barbearia().getId()))
                .andExpect(jsonPath("$.imagem").value(url))
                .andExpect(jsonPath("$.imagem", not(startsWith("http"))));
    }
}
