package com.barberconnect.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.barberconnect.model.CanceladoPor;
import com.barberconnect.model.Role;
import com.barberconnect.model.StatusAgendamento;
import com.barberconnect.model.Usuario;
import com.barberconnect.repository.AgendamentoRepository;
import com.barberconnect.repository.UsuarioRepository;
import com.barberconnect.support.Dados.Cenario;
import com.barberconnect.support.IntegracaoBase;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** CRUD 1 — usuários (ADMIN) e efeitos das desativações (requisitos.md §3.6). */
class UsuarioIT extends IntegracaoBase {

    @Autowired
    private UsuarioRepository usuarios;
    @Autowired
    private AgendamentoRepository agendamentos;

    private Map<String, Object> novoUsuario(String email, String role) {
        Map<String, Object> corpo = new HashMap<>();
        corpo.put("nome", "Paulo Dono");
        corpo.put("email", email);
        corpo.put("telefone", "11912345678");
        corpo.put("role", role);
        corpo.put("senhaProvisoria", "Provisoria1");
        return corpo;
    }

    @Test
    void adminListaComFiltrosEPaginacao() throws Exception {
        Cenario c = dados.cenario();

        mvc.perform(get("/api/usuarios?role=CLIENTE&size=1&sort=nome").header("Authorization", "Bearer " + c.tokenAdmin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElementos").value(2))
                .andExpect(jsonPath("$.totalPaginas").value(2))
                .andExpect(jsonPath("$.conteudo.length()").value(1))
                .andExpect(jsonPath("$.conteudo[0].nome").value("Carla Cliente"));
        mvc.perform(get("/api/usuarios?busca=bruno").header("Authorization", "Bearer " + c.tokenAdmin()))
                .andExpect(jsonPath("$.totalElementos").value(1))
                .andExpect(jsonPath("$.conteudo[0].role").value("BARBEIRO"));
        mvc.perform(get("/api/usuarios?busca=%25").header("Authorization", "Bearer " + c.tokenAdmin()))
                .andExpect(jsonPath("$.totalElementos").value(0));
        mvc.perform(get("/api/usuarios?sort=senhaHash").header("Authorization", "Bearer " + c.tokenAdmin()))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/usuarios/" + c.cliente().getId()).header("Authorization", "Bearer " + c.tokenAdmin()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value(c.cliente().getEmail()));
        mvc.perform(get("/api/usuarios/999999").header("Authorization", "Bearer " + c.tokenAdmin()))
                .andExpect(status().isNotFound());
    }

    @Test
    void adminCriaComSenhaProvisoriaENaoCriaBarbeiro() throws Exception {
        Cenario c = dados.cenario();

        mvc.perform(comCorpo(post("/api/usuarios"), c.tokenAdmin(), novoUsuario("paulo@teste.test", "PROPRIETARIO")))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.deveAlterarSenha").value(true));
        mvc.perform(comCorpo(post("/api/usuarios"), c.tokenAdmin(), novoUsuario("PAULO@teste.test", "CLIENTE")))
                .andExpect(status().isConflict());
        mvc.perform(comCorpo(post("/api/usuarios"), c.tokenAdmin(), novoUsuario("barbeiro@teste.test", "BARBEIRO")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminAtualizaDadosEDefineSenhaProvisoria() throws Exception {
        Cenario c = dados.cenario();
        Map<String, Object> corpo = Map.of("nome", "Carla Atualizada", "email", c.outroCliente().getEmail(),
                "telefone", "11900001111", "ativo", true);

        mvc.perform(comCorpo(put("/api/usuarios/" + c.cliente().getId()), c.tokenAdmin(), corpo))
                .andExpect(status().isConflict());
        mvc.perform(comCorpo(put("/api/usuarios/" + c.cliente().getId()), c.tokenAdmin(),
                        Map.of("nome", "Carla Atualizada", "email", "carla.nova@teste.test", "telefone", "11900001111",
                                "ativo", true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("carla.nova@teste.test"));

        mvc.perform(comCorpo(patch("/api/usuarios/" + c.cliente().getId() + "/senha-provisoria"), c.tokenAdmin(),
                        Map.of("senhaProvisoria", "Provisoria9")))
                .andExpect(status().isNoContent());
        assertThat(usuarios.findById(c.cliente().getId()).orElseThrow().isDeveAlterarSenha()).isTrue();
    }

    @Test
    void usuarioAtualizaOProprioPerfil() throws Exception {
        Cenario c = dados.cenario();

        mvc.perform(comCorpo(put("/api/usuarios/me"), c.tokenCliente(), Map.of("nome", "Carla S.", "telefone", "(21) 99999-0000")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Carla S."))
                .andExpect(jsonPath("$.telefone").value("21999990000"))
                .andExpect(jsonPath("$.role").value("CLIENTE"));
    }

    @Test
    void desativarClienteCancelaOsAgendamentosFuturosPeloSistema() throws Exception {
        Cenario c = dados.cenario();
        var futuro = dados.agendamento(c.cliente(), c.barbeiro(), c.corte(), HOJE.plusDays(1), "10:00");
        var passado = dados.agendamento(c.cliente(), c.barbeiro(), c.corte(), HOJE.minusDays(1), "10:00");

        mvc.perform(delete("/api/usuarios/" + c.cliente().getId()).header("Authorization", "Bearer " + c.tokenAdmin()))
                .andExpect(status().isNoContent());

        var cancelado = agendamentos.findById(futuro.getId()).orElseThrow();
        assertThat(cancelado.getStatus()).isEqualTo(StatusAgendamento.CANCELLED);
        assertThat(cancelado.getCanceladoPor()).isEqualTo(CanceladoPor.SISTEMA);
        assertThat(agendamentos.findById(passado.getId()).orElseThrow().getStatus()).isEqualTo(StatusAgendamento.CONFIRMED);
        assertThat(usuarios.findById(c.cliente().getId()).orElseThrow().isAtivo()).isFalse();

        // desativar de novo não tem efeito; reativar pelo PUT devolve o acesso
        mvc.perform(delete("/api/usuarios/" + c.cliente().getId()).header("Authorization", "Bearer " + c.tokenAdmin()))
                .andExpect(status().isNoContent());
        mvc.perform(comCorpo(put("/api/usuarios/" + c.cliente().getId()), c.tokenAdmin(),
                        Map.of("nome", "Carla", "email", c.cliente().getEmail(), "telefone", "11987654321", "ativo", true)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.ativo").value(true));
    }

    @Test
    void desativarBarbeiroCancelaOsAtendimentosFuturos() throws Exception {
        Cenario c = dados.cenario();
        var futuro = dados.agendamento(c.cliente(), c.barbeiro(), c.corte(), HOJE.plusDays(2), "15:00");

        mvc.perform(delete("/api/usuarios/" + c.usuarioBarbeiro().getId()).header("Authorization", "Bearer " + c.tokenAdmin()))
                .andExpect(status().isNoContent());

        assertThat(agendamentos.findById(futuro.getId()).orElseThrow().getCanceladoPor()).isEqualTo(CanceladoPor.SISTEMA);
        mvc.perform(get("/api/barbeiros/" + c.barbeiro().getId())).andExpect(status().isNotFound());
    }

    @Test
    void travasDaDesativacao() throws Exception {
        Cenario c = dados.cenario();

        // proprietário com barbearia ATIVA
        mvc.perform(delete("/api/usuarios/" + c.dono().getId()).header("Authorization", "Bearer " + c.tokenAdmin()))
                .andExpect(status().isConflict());
        // a própria conta de administrador
        mvc.perform(delete("/api/usuarios/" + c.admin().getId()).header("Authorization", "Bearer " + c.tokenAdmin()))
                .andExpect(status().isConflict());
        // outro administrador pode ser desativado enquanto restar um ativo
        Usuario segundo = dados.usuario("Segundo Admin", Role.ADMIN);
        mvc.perform(delete("/api/usuarios/" + segundo.getId()).header("Authorization", "Bearer " + c.tokenAdmin()))
                .andExpect(status().isNoContent());
    }
}
