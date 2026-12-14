package com.barberconnect.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.barberconnect.model.Role;
import com.barberconnect.model.StatusAgendamento;
import com.barberconnect.repository.AgendamentoRepository;
import com.barberconnect.support.Dados.Cenario;
import com.barberconnect.support.IntegracaoBase;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Prova da ausência de condição de corrida (arquitetura.md §8.2): várias requisições simultâneas
 * disputam a agenda do mesmo barbeiro contra um MySQL real; exatamente uma vence.
 */
class ConcorrenciaAgendamentoIT extends IntegracaoBase {

    private static final int CONCORRENTES = 10;

    @Autowired
    private AgendamentoRepository agendamentos;

    private List<Integer> disputar(Cenario c, List<String> tokens, List<String> horarios) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(tokens.size());
        CountDownLatch largada = new CountDownLatch(1);
        try {
            List<Future<Integer>> resultados = new ArrayList<>();
            for (int i = 0; i < tokens.size(); i++) {
                String token = tokens.get(i);
                String horario = horarios.get(i % horarios.size());
                Callable<Integer> tarefa = () -> {
                    largada.await();
                    return mvc.perform(comCorpo(post("/api/agendamentos"), token, Map.of(
                                    "barbeariaId", c.barbearia().getId(), "barbeiroId", c.barbeiro().getId(),
                                    "servicoId", c.corte().getId(), "data", "2030-01-08", "horarioInicio", horario)))
                            .andReturn().getResponse().getStatus();
                };
                resultados.add(executor.submit(tarefa));
            }
            largada.countDown();
            List<Integer> status = new ArrayList<>();
            for (Future<Integer> resultado : resultados) {
                status.add(resultado.get(60, TimeUnit.SECONDS));
            }
            return status;
        } finally {
            executor.shutdownNow();
        }
    }

    private List<String> clientes(int quantidade) {
        List<String> tokens = new ArrayList<>();
        for (int i = 0; i < quantidade; i++) {
            tokens.add(dados.token(dados.usuario("Cliente Concorrente", Role.CLIENTE)));
        }
        return tokens;
    }

    @Test
    void dezClientesNoMesmoHorarioResultamEmUmaReservaENoveConflitos() throws Exception {
        Cenario c = dados.cenario();

        List<Integer> status = disputar(c, clientes(CONCORRENTES), List.of("10:00"));

        assertThat(status).containsOnly(201, 409);
        assertThat(status).filteredOn(s -> s == 201).hasSize(1);
        assertThat(status).filteredOn(s -> s == 409).hasSize(CONCORRENTES - 1);
        assertThat(agendamentos.findAll()).hasSize(1)
                .allSatisfy(a -> assertThat(a.getStatus()).isEqualTo(StatusAgendamento.CONFIRMED));
    }

    @Test
    void horariosDiferentesQueSeSobrepoemTambemSaoSerializados() throws Exception {
        Cenario c = dados.cenario();

        // 10:00–10:30 e 10:15–10:45 não podem coexistir (a UNIQUE sozinha não pegaria este caso)
        List<Integer> status = disputar(c, clientes(CONCORRENTES), List.of("10:00", "10:15"));

        assertThat(status).filteredOn(s -> s == 201).hasSize(1);
        assertThat(agendamentos.count()).isEqualTo(1);
    }

    @Test
    void cliqueDuploDoMesmoClienteGeraUmUnicoAgendamento() throws Exception {
        Cenario c = dados.cenario();

        List<Integer> status = disputar(c, List.of(c.tokenCliente(), c.tokenCliente()), List.of("14:00"));

        assertThat(status).containsExactlyInAnyOrder(201, 409);
        assertThat(agendamentos.count()).isEqualTo(1);
    }
}
