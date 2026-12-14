package com.barberconnect.integracao;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.barberconnect.model.Agendamento;
import com.barberconnect.model.CanceladoPor;
import com.barberconnect.model.Role;
import com.barberconnect.model.StatusAgendamento;
import com.barberconnect.support.Dados.Cenario;
import com.barberconnect.support.IntegracaoBase;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

/** Dashboards com dados reais (RF07, RF18, RF27, RF29). */
class DashboardIT extends IntegracaoBase {

    private Cenario cenarioComHistorico() {
        Cenario c = dados.cenario();
        dados.agendamento(c.cliente(), c.barbeiro(), c.corte(), HOJE, "15:00");              // hoje, futuro
        dados.agendamento(c.cliente(), c.barbeiro(), c.barba(), HOJE.plusDays(1), "10:00"); // amanhã
        Agendamento concluido = dados.agendamento(c.cliente(), c.barbeiro(), c.corte(), HOJE.minusDays(2), "10:00");
        concluido.setStatus(StatusAgendamento.COMPLETED);
        dados.salvar(concluido);
        Agendamento cancelado = dados.agendamento(c.outroCliente(), c.barbeiro(), c.corte(), HOJE.plusDays(1), "11:00");
        cancelado.cancelar(CanceladoPor.CLIENTE, null, INICIO);
        dados.salvar(cancelado);
        dados.bloqueio(c.barbeiro(), HOJE.plusDays(4), "14:00", "16:00", c.usuarioBarbeiro());
        return c;
    }

    private ResultActions painel(String rota, String token) throws Exception {
        return mvc.perform(get(rota).header("Authorization", "Bearer " + token));
    }

    @Test
    void painelDoCliente() throws Exception {
        Cenario c = cenarioComHistorico();

        painel("/api/dashboard/cliente", c.tokenCliente())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.proximoAgendamento.data").value("2030-01-07"))
                .andExpect(jsonPath("$.proximoAgendamento.horarioInicio").value("15:00"))
                .andExpect(jsonPath("$.agendamentosFuturos").value(2))
                .andExpect(jsonPath("$.limiteAgendamentosFuturos").value(5))
                .andExpect(jsonPath("$.ultimosAtendimentos.length()").value(1))
                .andExpect(jsonPath("$.ultimosAtendimentos[0].status").value("COMPLETED"));
        painel("/api/dashboard/cliente", dados.token(dados.usuario("Novo", Role.CLIENTE)))
                .andExpect(jsonPath("$.proximoAgendamento").doesNotExist())
                .andExpect(jsonPath("$.agendamentosFuturos").value(0));
    }

    @Test
    void painelDoBarbeiro() throws Exception {
        Cenario c = cenarioComHistorico();

        painel("/api/dashboard/barbeiro", c.tokenBarbeiro())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value("2030-01-07"))
                .andExpect(jsonPath("$.atendimentosDoDia.length()").value(1))
                .andExpect(jsonPath("$.proximosAtendimentos.length()").value(2))
                .andExpect(jsonPath("$.concluidosNoMes").value(1))
                .andExpect(jsonPath("$.bloqueiosFuturos.length()").value(1));
        painel("/api/dashboard/barbeiro?data=2030-01-08", c.tokenBarbeiro())
                .andExpect(jsonPath("$.atendimentosDoDia.length()").value(1))
                .andExpect(jsonPath("$.atendimentosDoDia[0].servico.nome").value("Barba"));
        painel("/api/dashboard/barbeiro", c.tokenDono()).andExpect(status().isNotFound());
        painel("/api/dashboard/barbeiro", c.tokenCliente()).andExpect(status().isForbidden());
    }

    @Test
    void painelDoProprietario() throws Exception {
        Cenario c = cenarioComHistorico();

        painel("/api/dashboard/proprietario?barbeariaId=" + c.barbearia().getId(), c.tokenDono())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.barbeariaNome").value("Navalha de Teste"))
                .andExpect(jsonPath("$.barbeirosAtivos").value(1))
                .andExpect(jsonPath("$.servicosAtivos").value(2))
                .andExpect(jsonPath("$.agendamentosHoje").value(1))
                .andExpect(jsonPath("$.agendamentosFuturos").value(2))
                .andExpect(jsonPath("$.concluidosNoMes").value(1))
                .andExpect(jsonPath("$.canceladosNoMes").value(1))
                .andExpect(jsonPath("$.faltasNoMes").value(0));
        painel("/api/dashboard/proprietario?barbeariaId=" + c.barbearia().getId(),
                dados.token(dados.usuario("Outro", Role.PROPRIETARIO)))
                .andExpect(status().isForbidden());
    }

    @Test
    void estatisticasDoAdmin() throws Exception {
        Cenario c = cenarioComHistorico();

        painel("/api/admin/estatisticas", c.tokenAdmin())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuarios[?(@.role == 'CLIENTE')].ativos").value(2))
                .andExpect(jsonPath("$.usuarios[?(@.role == 'ADMIN')].ativos").value(1))
                .andExpect(jsonPath("$.barbearias.ATIVA").value(1))
                .andExpect(jsonPath("$.barbearias.SUSPENSA").value(0))
                .andExpect(jsonPath("$.agendamentosTotal.CONFIRMED").value(2))
                .andExpect(jsonPath("$.agendamentosTotal.CANCELLED").value(1))
                .andExpect(jsonPath("$.agendamentosNoMes.COMPLETED").value(1))
                .andExpect(jsonPath("$.agendamentosNoMes.NO_SHOW").value(0));
    }
}
