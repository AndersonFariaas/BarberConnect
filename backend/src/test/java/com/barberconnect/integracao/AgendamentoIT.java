package com.barberconnect.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.barberconnect.model.Agendamento;
import com.barberconnect.model.Barbearia;
import com.barberconnect.model.Barbeiro;
import com.barberconnect.model.Role;
import com.barberconnect.model.Servico;
import com.barberconnect.model.StatusAgendamento;
import com.barberconnect.model.StatusBarbearia;
import com.barberconnect.repository.AgendamentoRepository;
import com.barberconnect.support.Dados.Cenario;
import com.barberconnect.support.IntegracaoBase;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

/** Agendamentos (RF13–RF17, RN24–RN35). Hoje = segunda 07/01/2030, 09:00. */
class AgendamentoIT extends IntegracaoBase {

    private static final String TERCA = "2030-01-08";

    @Autowired
    private AgendamentoRepository agendamentos;
    @Autowired
    private TransactionTemplate transacao;

    private Map<String, Object> pedido(Long barbeariaId, Long barbeiroId, Long servicoId, String data, String hora) {
        Map<String, Object> corpo = new HashMap<>();
        corpo.put("barbeariaId", barbeariaId);
        corpo.put("barbeiroId", barbeiroId);
        corpo.put("servicoId", servicoId);
        corpo.put("data", data);
        corpo.put("horarioInicio", hora);
        corpo.put("observacao", "  Pode ser na máquina 2  ");
        return corpo;
    }

    private ResultActions agendar(String token, Cenario c, Servico servico, String data, String hora) throws Exception {
        return mvc.perform(comCorpo(post("/api/agendamentos"), token,
                pedido(c.barbearia().getId(), c.barbeiro().getId(), servico.getId(), data, hora)));
    }

    private long id(ResultActions resultado) throws Exception {
        return json.readTree(resultado.andReturn().getResponse().getContentAsString()).get("id").asLong();
    }

    private ResultActions cancelar(long id, String token, String motivo) throws Exception {
        return mvc.perform(comCorpo(patch("/api/agendamentos/" + id + "/cancelar"), token,
                motivo == null ? Map.of() : Map.of("motivo", motivo)));
    }

    private ResultActions reagendar(long id, String token, String data, String hora) throws Exception {
        return mvc.perform(comCorpo(put("/api/agendamentos/" + id), token, Map.of("data", data, "horarioInicio", hora)));
    }

    private ResultActions mudarStatus(long id, String token, String novo) throws Exception {
        return mvc.perform(comCorpo(patch("/api/agendamentos/" + id + "/status"), token, Map.of("status", novo)));
    }

    @Test
    void reservaNasceConfirmadaComSnapshotEOcupaOHorario() throws Exception {
        Cenario c = dados.cenario();

        agendar(c.tokenCliente(), c, c.corte(), TERCA, "10:00")
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.data").value(TERCA))
                .andExpect(jsonPath("$.horarioInicio").value("10:00"))
                .andExpect(jsonPath("$.horarioFim").value("10:30"))
                .andExpect(jsonPath("$.preco").value(50.0))
                .andExpect(jsonPath("$.duracaoMinutos").value(30))
                .andExpect(jsonPath("$.observacao").value("Pode ser na máquina 2"))
                .andExpect(jsonPath("$.barbearia.nome").value("Navalha de Teste"))
                .andExpect(jsonPath("$.barbeiro.nome").value("Bruno Barbeiro"))
                .andExpect(jsonPath("$.servico.nome").value("Corte masculino"))
                .andExpect(jsonPath("$.cliente.nome").value("Carla Cliente"))
                .andExpect(jsonPath("$.cliente.email").doesNotExist())
                .andExpect(jsonPath("$.cancelamento").doesNotExist())
                .andExpect(jsonPath("$.acoes.podeCancelar").value(true))
                .andExpect(jsonPath("$.acoes.podeReagendar").value(true))
                .andExpect(jsonPath("$.acoes.podeAtualizarStatus").value(false));

        mvc.perform(get("/api/disponibilidade").param("barbeiroId", c.barbeiro().getId().toString())
                        .param("servicoId", c.corte().getId().toString()).param("data", TERCA))
                .andExpect(jsonPath("$.horarios", not(hasItem("10:00"))));
    }

    @Test
    void horarioOcupadoResponde409MasHorarioEncostadoEPermitido() throws Exception {
        Cenario c = dados.cenario();
        agendar(c.tokenCliente(), c, c.corte(), TERCA, "10:00").andExpect(status().isCreated());

        agendar(c.tokenOutroCliente(), c, c.corte(), TERCA, "10:00")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("OCUPADO"));
        agendar(c.tokenOutroCliente(), c, c.barba(), TERCA, "09:30")
                .andExpect(status().isConflict());
        agendar(c.tokenOutroCliente(), c, c.corte(), TERCA, "10:30").andExpect(status().isCreated());
        agendar(c.tokenOutroCliente(), c, c.corte(), TERCA, "09:30").andExpect(status().isCreated());
    }

    @Test
    void regrasDeHorarioRespondem422ComOMotivo() throws Exception {
        Cenario c = dados.cenario();
        dados.folga(c.barbeiro(), HOJE.plusDays(2), c.dono());
        dados.bloqueio(c.barbeiro(), HOJE.plusDays(3), "14:00", "15:00", c.dono());
        String[][] casos = {
            {TERCA, "10:10", "FORA_DA_GRADE"},
            {TERCA, "11:45", "NO_INTERVALO"},
            {TERCA, "17:45", "FORA_DO_EXPEDIENTE"},
            {TERCA, "08:00", "FORA_DO_EXPEDIENTE"},
            {"2030-01-06", "10:00", "DATA_PASSADA"},
            {"2030-01-07", "09:15", "ANTECEDENCIA_MINIMA"},
            {"2030-01-13", "10:00", "DIA_FECHADO"},
            {"2030-01-09", "10:00", "FOLGA"},
            {"2030-01-10", "14:30", "BLOQUEIO"},
            {"2030-03-20", "10:00", "FORA_DO_HORIZONTE"}
        };
        for (String[] caso : casos) {
            agendar(c.tokenCliente(), c, c.corte(), caso[0], caso[1])
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.codigo").value(caso[2]));
        }
        assertThat(agendamentos.count()).isZero();
    }

    @Test
    void barbeiroServicoEBarbeariaPrecisamCombinar() throws Exception {
        Cenario c = dados.cenario();
        Barbearia filial = dados.barbearia(c.dono(), "Filial", "São Paulo", "Pinheiros");
        Servico naoExecuta = dados.servico(c.barbearia(), "Pigmentação", "80.00", 60);

        mvc.perform(comCorpo(post("/api/agendamentos"), c.tokenCliente(),
                        pedido(filial.getId(), c.barbeiro().getId(), c.corte().getId(), TERCA, "10:00")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("BARBEIRO_DE_OUTRA_BARBEARIA"));
        agendar(c.tokenCliente(), c, naoExecuta, TERCA, "10:00")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("SERVICO_INDISPONIVEL"));
        mvc.perform(comCorpo(post("/api/agendamentos"), c.tokenCliente(),
                        pedido(c.barbearia().getId(), 999999L, c.corte().getId(), TERCA, "10:00")))
                .andExpect(status().isNotFound());

        Servico barba = c.barba();
        barba.setAtivo(false);
        dados.salvar(barba);
        agendar(c.tokenCliente(), c, barba, TERCA, "10:00")
                .andExpect(jsonPath("$.codigo").value("SERVICO_INDISPONIVEL"));

        Barbearia suspensa = c.barbearia();
        suspensa.setStatus(StatusBarbearia.SUSPENSA);
        dados.salvar(suspensa);
        agendar(c.tokenCliente(), c, c.corte(), TERCA, "10:00")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("BARBEARIA_INDISPONIVEL"));
    }

    @Test
    void barbeiroComLoginDesativadoNaoRecebeAgendamentos() throws Exception {
        Cenario c = dados.cenario();
        var usuario = c.usuarioBarbeiro();
        usuario.setAtivo(false);
        dados.salvar(usuario);

        agendar(c.tokenCliente(), c, c.corte(), TERCA, "10:00")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("BARBEIRO_INDISPONIVEL"));
    }

    @Test
    void clienteSemSobreposicaoEntreBarbeariasENoMaximoCincoFuturos() throws Exception {
        Cenario c = dados.cenario();
        var outroDono = dados.usuario("Outro Dono", Role.PROPRIETARIO);
        Barbearia outra = dados.barbearia(outroDono, "Outra", "São Paulo", "Mooca");
        dados.semanaPadrao(outra);
        Servico corte2 = dados.servico(outra, "Corte", "40.00", 30);
        Barbeiro barbeiro2 = dados.barbeiro(dados.usuario("Gil", Role.BARBEIRO), outra, corte2);

        agendar(c.tokenCliente(), c, c.corte(), TERCA, "10:00").andExpect(status().isCreated());
        mvc.perform(comCorpo(post("/api/agendamentos"), c.tokenCliente(),
                        pedido(outra.getId(), barbeiro2.getId(), corte2.getId(), TERCA, "10:15")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("CONFLITO_CLIENTE"));

        for (String data : new String[] {"2030-01-09", "2030-01-10", "2030-01-11", "2030-01-12"}) {
            agendar(c.tokenCliente(), c, c.corte(), data, "10:00").andExpect(status().isCreated());
        }
        agendar(c.tokenCliente(), c, c.corte(), "2030-01-14", "10:00")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("LIMITE_AGENDAMENTOS"));
    }

    @Test
    void corpoInvalido() throws Exception {
        Cenario c = dados.cenario();
        mvc.perform(comCorpo(post("/api/agendamentos"), c.tokenCliente(), Map.of("data", "amanhã")))
                .andExpect(status().isBadRequest());
        mvc.perform(comCorpo(post("/api/agendamentos"), c.tokenCliente(), Map.of("observacao", "x")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos[*].campo", hasItem("barbeiroId")))
                .andExpect(jsonPath("$.campos[*].campo", hasItem("horarioInicio")));
    }

    @Test
    void listagemTemEscopoAutomaticoPorPerfil() throws Exception {
        Cenario c = dados.cenario();
        dados.agendamento(c.cliente(), c.barbeiro(), c.corte(), HOJE.plusDays(1), "10:00");
        dados.agendamento(c.outroCliente(), c.barbeiro(), c.corte(), HOJE.plusDays(1), "11:00");
        Agendamento passado = dados.agendamento(c.cliente(), c.barbeiro(), c.corte(), HOJE.minusDays(2), "10:00");
        passado.setStatus(StatusAgendamento.COMPLETED);
        dados.salvar(passado);
        var outroDono = dados.usuario("Outro Dono", Role.PROPRIETARIO);
        Barbearia outra = dados.barbearia(outroDono, "Outra", "São Paulo", "Mooca");
        Servico corte2 = dados.servico(outra, "Corte", "40.00", 30);
        Barbeiro barbeiro2 = dados.barbeiro(dados.usuario("Gil", Role.BARBEIRO), outra, corte2);
        dados.agendamento(c.outroCliente(), barbeiro2, corte2, HOJE.plusDays(2), "10:00");

        listar(c.tokenCliente(), "").andExpect(jsonPath("$.totalElementos").value(2));
        listar(c.tokenCliente(), "?periodo=FUTUROS")
                .andExpect(jsonPath("$.totalElementos").value(1))
                .andExpect(jsonPath("$.conteudo[0].horarioInicio").value("10:00"));
        listar(c.tokenCliente(), "?periodo=HISTORICO")
                .andExpect(jsonPath("$.conteudo[0].status").value("COMPLETED"))
                .andExpect(jsonPath("$.conteudo[0].acoes.podeCancelar").value(false));
        listar(c.tokenBarbeiro(), "").andExpect(jsonPath("$.totalElementos").value(3));
        listar(c.tokenDono(), "").andExpect(jsonPath("$.totalElementos").value(3));
        listar(dados.token(outroDono), "").andExpect(jsonPath("$.totalElementos").value(1));
        listar(c.tokenAdmin(), "").andExpect(jsonPath("$.totalElementos").value(4));
        listar(c.tokenAdmin(), "?status=COMPLETED").andExpect(jsonPath("$.totalElementos").value(1));
        listar(c.tokenAdmin(), "?barbeariaId=" + outra.getId()).andExpect(jsonPath("$.totalElementos").value(1));
        listar(c.tokenAdmin(), "?barbeiroId=" + c.barbeiro().getId() + "&dataInicio=2030-01-08&dataFim=2030-01-08")
                .andExpect(jsonPath("$.totalElementos").value(2));
        mvc.perform(get("/api/agendamentos?sort=observacao").header("Authorization", "Bearer " + c.tokenAdmin()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos[0].campo").value("sort"));
        listar(c.tokenAdmin(), "?size=500").andExpect(jsonPath("$.tamanho").value(50));
    }

    private ResultActions listar(String token, String filtros) throws Exception {
        return mvc.perform(get("/api/agendamentos" + filtros).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void detalheSoParaParticipantesDonoEAdmin() throws Exception {
        Cenario c = dados.cenario();
        long id = dados.agendamento(c.cliente(), c.barbeiro(), c.corte(), HOJE.plusDays(1), "10:00").getId();
        String rota = "/api/agendamentos/" + id;

        mvc.perform(get(rota).header("Authorization", "Bearer " + c.tokenOutroCliente())).andExpect(status().isForbidden());
        mvc.perform(get(rota).header("Authorization", "Bearer " + c.tokenCliente())).andExpect(status().isOk());
        mvc.perform(get(rota).header("Authorization", "Bearer " + c.tokenBarbeiro()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.acoes.podeReagendar").value(false))
                .andExpect(jsonPath("$.acoes.podeCancelar").value(true));
        mvc.perform(get(rota).header("Authorization", "Bearer " + c.tokenDono()))
                .andExpect(jsonPath("$.acoes.podeReagendar").value(true));
        mvc.perform(get(rota).header("Authorization", "Bearer " + c.tokenAdmin()))
                .andExpect(jsonPath("$.acoes.podeReagendar").value(false))
                .andExpect(jsonPath("$.acoes.podeCancelar").value(true));
        mvc.perform(get("/api/agendamentos/999999").header("Authorization", "Bearer " + c.tokenAdmin()))
                .andExpect(status().isNotFound());
    }

    @Test
    void reagendamentoMantemBarbeiroServicoESnapshot() throws Exception {
        Cenario c = dados.cenario();
        long id = id(agendar(c.tokenCliente(), c, c.corte(), TERCA, "10:00").andExpect(status().isCreated()));
        dados.agendamento(c.outroCliente(), c.barbeiro(), c.corte(), HOJE.plusDays(1), "16:00");
        Servico corte = c.corte();
        corte.setPreco(new java.math.BigDecimal("99.00"));
        dados.salvar(corte);

        reagendar(id, c.tokenCliente(), TERCA, "15:00")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.horarioInicio").value("15:00"))
                .andExpect(jsonPath("$.horarioFim").value("15:30"))
                .andExpect(jsonPath("$.preco").value(50.0))
                .andExpect(jsonPath("$.observacao").value("Pode ser na máquina 2"));
        // sobrepor o próprio horário antigo é permitido
        reagendar(id, c.tokenCliente(), TERCA, "15:15").andExpect(status().isOk());
        reagendar(id, c.tokenCliente(), TERCA, "15:45")
                .andExpect(status().isConflict()).andExpect(jsonPath("$.codigo").value("OCUPADO"));
        reagendar(id, c.tokenCliente(), TERCA, "15:20")
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.codigo").value("FORA_DA_GRADE"));
        reagendar(id, c.tokenBarbeiro(), TERCA, "09:00").andExpect(status().isForbidden());
        reagendar(id, c.tokenOutroCliente(), TERCA, "09:00").andExpect(status().isForbidden());
        reagendar(id, c.tokenDono(), TERCA, "09:00").andExpect(status().isOk());

        relogio.definir(LocalDateTime.of(2030, 1, 8, 7, 30)); // 1h30 antes
        reagendar(id, c.tokenCliente(), TERCA, "11:00")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("PRAZO_EXPIRADO"));
        relogio.definir(LocalDateTime.of(2030, 1, 8, 9, 5));
        reagendar(id, c.tokenDono(), TERCA, "11:00")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("ATENDIMENTO_INICIADO"));
    }

    @Test
    void cancelamentoPorCadaPapel() throws Exception {
        Cenario c = dados.cenario();
        long doCliente = id(agendar(c.tokenCliente(), c, c.corte(), TERCA, "10:00"));

        cancelar(doCliente, c.tokenOutroCliente(), null).andExpect(status().isForbidden());
        cancelar(doCliente, c.tokenCliente(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancelamento.canceladoPor").value("CLIENTE"))
                .andExpect(jsonPath("$.cancelamento.data").exists())
                .andExpect(jsonPath("$.acoes.podeCancelar").value(false));
        cancelar(doCliente, c.tokenCliente(), null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("ESTADO_FINAL"));
        // o horário volta a ficar livre na hora
        long doOutro = id(agendar(c.tokenOutroCliente(), c, c.corte(), TERCA, "10:00").andExpect(status().isCreated()));

        cancelar(doOutro, c.tokenBarbeiro(), null).andExpect(status().isBadRequest());
        cancelar(doOutro, c.tokenBarbeiro(), "  ").andExpect(status().isBadRequest());
        cancelar(doOutro, c.tokenBarbeiro(), "Imprevisto")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cancelamento.canceladoPor").value("BARBEIRO"))
                .andExpect(jsonPath("$.cancelamento.motivo").value("Imprevisto"));

        long terceiro = id(agendar(c.tokenCliente(), c, c.corte(), TERCA, "11:00"));
        cancelar(terceiro, c.tokenDono(), "Reforma")
                .andExpect(jsonPath("$.cancelamento.canceladoPor").value("PROPRIETARIO"));
        long quarto = id(agendar(c.tokenCliente(), c, c.corte(), TERCA, "14:00"));
        cancelar(quarto, c.tokenAdmin(), null).andExpect(status().isBadRequest());
        cancelar(quarto, c.tokenAdmin(), "Moderação")
                .andExpect(jsonPath("$.cancelamento.canceladoPor").value("ADMIN"));
    }

    @Test
    void prazosDoCancelamento() throws Exception {
        Cenario c = dados.cenario();
        long id = id(agendar(c.tokenCliente(), c, c.corte(), TERCA, "10:00"));

        relogio.definir(LocalDateTime.of(2030, 1, 8, 8, 0)); // exatamente 2 h antes: ainda pode
        mvc.perform(get("/api/agendamentos/" + id).header("Authorization", "Bearer " + c.tokenCliente()))
                .andExpect(jsonPath("$.acoes.podeCancelar").value(true));
        relogio.definir(LocalDateTime.of(2030, 1, 8, 8, 1));
        cancelar(id, c.tokenCliente(), null)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("PRAZO_EXPIRADO"));

        relogio.definir(LocalDateTime.of(2030, 1, 8, 10, 0));
        cancelar(id, c.tokenBarbeiro(), "Atrasou")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("ATENDIMENTO_INICIADO"));
        cancelar(id, c.tokenAdmin(), "Moderação").andExpect(status().isOk());
    }

    @Test
    void conclusaoEFaltaSoDepoisDoInicio() throws Exception {
        Cenario c = dados.cenario();
        long primeiro = id(agendar(c.tokenCliente(), c, c.corte(), TERCA, "10:00"));
        long segundo = id(agendar(c.tokenOutroCliente(), c, c.corte(), TERCA, "11:00"));

        mudarStatus(primeiro, c.tokenBarbeiro(), "COMPLETED")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("ANTES_DO_INICIO"));
        mudarStatus(primeiro, c.tokenBarbeiro(), "CANCELLED").andExpect(status().isBadRequest());
        mudarStatus(primeiro, c.tokenBarbeiro(), "XPTO").andExpect(status().isBadRequest());

        relogio.definir(LocalDateTime.of(2030, 1, 8, 11, 5));
        mvc.perform(get("/api/agendamentos/" + primeiro).header("Authorization", "Bearer " + c.tokenBarbeiro()))
                .andExpect(jsonPath("$.acoes.podeAtualizarStatus").value(true))
                .andExpect(jsonPath("$.acoes.podeCancelar").value(false));
        mudarStatus(primeiro, c.tokenCliente(), "COMPLETED").andExpect(status().isForbidden());
        mudarStatus(primeiro, c.tokenBarbeiro(), "COMPLETED")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
        mudarStatus(primeiro, c.tokenBarbeiro(), "NO_SHOW")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("ESTADO_FINAL"));
        mudarStatus(segundo, c.tokenDono(), "NO_SHOW")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NO_SHOW"));
        cancelar(segundo, c.tokenAdmin(), "Tarde demais").andExpect(status().isConflict());
    }

    @Test
    void agendamentoPendenteNaoPodeSerConcluido() throws Exception {
        Cenario c = dados.cenario();
        Agendamento pendente = dados.agendamento(c.cliente(), c.barbeiro(), c.corte(), HOJE, "09:00");
        pendente.setStatus(StatusAgendamento.PENDING);
        dados.salvar(pendente);
        relogio.definir(LocalDateTime.of(2030, 1, 7, 9, 10));

        mudarStatus(pendente.getId(), c.tokenBarbeiro(), "COMPLETED")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("NAO_CONFIRMADO"));
    }

    @Test
    void versaoDetectaAtualizacaoConcorrente() {
        Cenario c = dados.cenario();
        long id = dados.agendamento(c.cliente(), c.barbeiro(), c.corte(), HOJE.plusDays(1), "10:00").getId();
        Agendamento copiaAntiga = agendamentos.findById(id).orElseThrow();

        transacao.executeWithoutResult(s -> agendamentos.findById(id).orElseThrow().setStatus(StatusAgendamento.NO_SHOW));
        copiaAntiga.setStatus(StatusAgendamento.COMPLETED);

        assertThatThrownBy(() -> agendamentos.saveAndFlush(copiaAntiga))
                .isInstanceOf(ObjectOptimisticLockingFailureException.class);
    }
}
