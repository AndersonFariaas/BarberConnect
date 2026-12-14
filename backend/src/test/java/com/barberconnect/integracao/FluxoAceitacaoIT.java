package com.barberconnect.integracao;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.barberconnect.support.IntegracaoBase;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Aceitação ponta a ponta, só pela API (como o frontend fará): do cadastro do proprietário até o
 * atendimento concluído aparecer no histórico do cliente.
 */
class FluxoAceitacaoIT extends IntegracaoBase {

    private JsonNode corpo(ResultActions resultado) throws Exception {
        return json.readTree(resultado.andReturn().getResponse().getContentAsString());
    }

    private String cadastrar(String nome, String email, String perfil) throws Exception {
        Map<String, Object> corpo = new HashMap<>();
        corpo.put("nome", nome);
        corpo.put("email", email);
        corpo.put("telefone", "11987654321");
        corpo.put("senha", "Fluxo2030");
        corpo.put("perfil", perfil);
        corpo.put("maiorDeIdade", true);
        corpo.put("aceiteTermos", true);
        return corpo(mvc.perform(comCorpo(post("/api/auth/register"), null, corpo)).andExpect(status().isCreated()))
                .get("token").asText();
    }

    @Test
    void doCadastroDaBarbeariaAoAtendimentoConcluido() throws Exception {
        // 1. O proprietário se cadastra
        String dono = cadastrar("Marina Souza", "marina@fluxo.test", "PROPRIETARIO");

        // 2. Cria a barbearia, que ainda não é agendável
        Map<String, Object> barbearia = new HashMap<>(Map.of("nome", "Barbearia do Fluxo", "telefone", "1133332222",
                "endereco", "Av. Paulista", "numero", "1000", "bairro", "Bela Vista", "cidade", "São Paulo",
                "estado", "SP", "cep", "01310100"));
        long barbeariaId = corpo(mvc.perform(comCorpo(post("/api/barbearias"), dono, barbearia))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.agendavel").value(false))).get("id").asLong();

        // 3. Define o expediente de segunda a sábado
        for (int dia = 1; dia <= 6; dia++) {
            mvc.perform(comCorpo(post("/api/horarios-funcionamento"), dono, Map.of("barbeariaId", barbeariaId,
                            "diaSemana", dia, "horaAbertura", "09:00", "horaFechamento", "19:00",
                            "intervaloInicio", "12:00", "intervaloFim", "13:00")))
                    .andExpect(status().isCreated());
        }

        // 4. Cadastra o serviço
        long servicoId = corpo(mvc.perform(comCorpo(post("/api/servicos"), dono, Map.of("barbeariaId", barbeariaId,
                        "nome", "Corte + barba", "preco", "75.00", "duracaoMinutos", 60)))
                .andExpect(status().isCreated())).get("id").asLong();

        // 5. Cadastra um barbeiro com senha provisória
        Map<String, Object> barbeiro = new HashMap<>(Map.of("barbeariaId", barbeariaId, "nome", "Diego Lima",
                "email", "diego@fluxo.test", "telefone", "11955554444", "senhaProvisoria", "Provisoria1",
                "servicoIds", List.of(servicoId)));
        long barbeiroId = corpo(mvc.perform(comCorpo(post("/api/barbeiros"), dono, barbeiro))
                .andExpect(status().isCreated())).get("id").asLong();

        // 6. A barbearia passa a ser agendável e aparece nos destaques
        mvc.perform(get("/api/barbearias/" + barbeariaId)).andExpect(jsonPath("$.agendavel").value(true));
        mvc.perform(get("/api/barbearias/destaques")).andExpect(jsonPath("$[0].id").value(barbeariaId));

        // 7. O barbeiro entra com a senha provisória e define a própria senha
        String tokenProvisorio = corpo(mvc.perform(comCorpo(post("/api/auth/login"), null,
                        Map.of("email", "diego@fluxo.test", "senha", "Provisoria1")))
                .andExpect(status().isOk())).get("token").asText();
        mvc.perform(get("/api/dashboard/barbeiro").header("Authorization", "Bearer " + tokenProvisorio))
                .andExpect(status().isForbidden());
        // a troca devolve o token da sessão; o da senha provisória deixa de valer (ADR-23)
        relogio.avancar(java.time.Duration.ofSeconds(1));
        String barbeiroToken = corpo(mvc.perform(comCorpo(patch("/api/auth/senha"), tokenProvisorio,
                        Map.of("senhaAtual", "Provisoria1", "novaSenha", "DiegoLima9", "aceiteTermos", true)))
                .andExpect(status().isOk())).get("token").asText();
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + tokenProvisorio))
                .andExpect(status().isUnauthorized());

        // 8. O cliente se cadastra e encontra a barbearia pela cidade e pelo serviço
        String cliente = cadastrar("João Pedro", "joao@fluxo.test", "CLIENTE");
        mvc.perform(get("/api/barbearias").param("cidade", "São Paulo").param("servico", "barba"))
                .andExpect(jsonPath("$.conteudo[0].id").value(barbeariaId));

        // 9. Consulta os dias com vaga e os horários de quinta-feira
        mvc.perform(get("/api/disponibilidade/dias").param("barbeiroId", String.valueOf(barbeiroId))
                        .param("servicoId", String.valueOf(servicoId)).param("mes", "2030-01"))
                .andExpect(jsonPath("$.dias", hasItem("2030-01-10")));
        mvc.perform(get("/api/disponibilidade").param("barbeiroId", String.valueOf(barbeiroId))
                        .param("servicoId", String.valueOf(servicoId)).param("data", "2030-01-10"))
                .andExpect(jsonPath("$.horarios", hasItem("14:00")))
                .andExpect(jsonPath("$.preco").value(75.0));

        // 10. Agenda quinta às 14:00
        long agendamentoId = corpo(mvc.perform(comCorpo(post("/api/agendamentos"), cliente, Map.of(
                        "barbeariaId", barbeariaId, "barbeiroId", barbeiroId, "servicoId", servicoId,
                        "data", "2030-01-10", "horarioInicio", "14:00")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.horarioFim").value("15:00"))).get("id").asLong();

        // 11. O cliente vê o próximo agendamento no painel
        mvc.perform(get("/api/dashboard/cliente").header("Authorization", "Bearer " + cliente))
                .andExpect(jsonPath("$.proximoAgendamento.id").value(agendamentoId));

        // 12. O barbeiro vê o atendimento na linha do tempo do dia
        mvc.perform(get("/api/disponibilidade/agenda-dia").param("barbeiroId", String.valueOf(barbeiroId))
                        .param("data", "2030-01-10").header("Authorization", "Bearer " + barbeiroToken))
                .andExpect(jsonPath("$.segmentos[?(@.tipo == 'OCUPADO')].atendimento.clienteNome").value("João Pedro"));

        // 13. O proprietário acompanha pelo painel
        mvc.perform(get("/api/dashboard/proprietario").param("barbeariaId", String.valueOf(barbeariaId))
                        .header("Authorization", "Bearer " + dono))
                .andExpect(jsonPath("$.agendamentosFuturos").value(1));

        // 14. Chega o dia: depois do início, o barbeiro registra a conclusão
        relogio.definir(LocalDateTime.of(2030, 1, 10, 15, 0));
        mvc.perform(comCorpo(patch("/api/agendamentos/" + agendamentoId + "/status"), barbeiroToken,
                        Map.of("status", "COMPLETED")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        // 15. O atendimento vai para o histórico do cliente, sem ações disponíveis
        mvc.perform(get("/api/agendamentos").param("periodo", "HISTORICO").header("Authorization", "Bearer " + cliente))
                .andExpect(jsonPath("$.conteudo[0].id").value(agendamentoId))
                .andExpect(jsonPath("$.conteudo[0].acoes.podeCancelar").value(false))
                .andExpect(jsonPath("$.conteudo[0].acoes.podeReagendar").value(false));

        // 16. E entra nas estatísticas do barbeiro
        mvc.perform(get("/api/dashboard/barbeiro").header("Authorization", "Bearer " + barbeiroToken))
                .andExpect(jsonPath("$.concluidosNoMes").value(1));
    }
}
