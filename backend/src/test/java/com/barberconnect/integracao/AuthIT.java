package com.barberconnect.integracao;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.emptyString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.barberconnect.model.Role;
import com.barberconnect.model.Usuario;
import com.barberconnect.repository.UsuarioRepository;
import com.barberconnect.support.Dados;
import com.barberconnect.support.IntegracaoBase;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

/** RF01–RF06, RN01–RN08: cadastro, login, token, senha provisória e força bruta. */
class AuthIT extends IntegracaoBase {

    @Autowired
    private UsuarioRepository usuarios;

    private Map<String, Object> cadastro(String email, String perfil) {
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("nome", "  Carla Souza ");
        corpo.put("email", email);
        corpo.put("telefone", "(11) 98765-4321");
        corpo.put("senha", "Segura123");
        corpo.put("perfil", perfil);
        corpo.put("maiorDeIdade", true);
        corpo.put("aceiteTermos", true);
        return corpo;
    }

    private String login(String email, String senha) throws Exception {
        String resposta = mvc.perform(comCorpo(post("/api/auth/login"), null, Map.of("email", email, "senha", senha)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(resposta).get("token").asText();
    }

    @Test
    void cadastroFazLoginAutomaticoNormalizaDadosENaoGuardaSenhaEmTextoPuro() throws Exception {
        String resposta = mvc.perform(comCorpo(post("/api/auth/register"), null, cadastro("Carla@Teste.TEST", "CLIENTE")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.token").value(not(emptyString())))
                .andExpect(jsonPath("$.expiraEm").exists())
                .andExpect(jsonPath("$.usuario.email").value("carla@teste.test"))
                .andExpect(jsonPath("$.usuario.nome").value("Carla Souza"))
                .andExpect(jsonPath("$.usuario.telefone").value("11987654321"))
                .andExpect(jsonPath("$.usuario.role").value("CLIENTE"))
                .andExpect(jsonPath("$.usuario.senhaHash").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        String token = json.readTree(resposta).get("token").asText();

        Usuario gravado = usuarios.findByEmail("carla@teste.test").orElseThrow();
        org.assertj.core.api.Assertions.assertThat(gravado.getSenhaHash()).startsWith("$2").doesNotContain("Segura123");
        org.assertj.core.api.Assertions.assertThat(gravado.getTermosAceitosEm()).isEqualTo(INICIO);

        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("carla@teste.test"))
                .andExpect(jsonPath("$.deveAlterarSenha").value(false))
                .andExpect(jsonPath("$.perfisBarbeiro").isEmpty());
    }

    @Test
    void emailDuplicadoIgnorandoMaiusculasResponde409() throws Exception {
        mvc.perform(comCorpo(post("/api/auth/register"), null, cadastro("dup@teste.test", "PROPRIETARIO")))
                .andExpect(status().isCreated());
        mvc.perform(comCorpo(post("/api/auth/register"), null, cadastro("DUP@teste.test", "CLIENTE")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void cadastroPublicoNaoCriaBarbeiroNemAdmin() throws Exception {
        for (String perfil : new String[] {"BARBEIRO", "ADMIN"}) {
            mvc.perform(comCorpo(post("/api/auth/register"), null, cadastro(perfil.toLowerCase() + "@teste.test", perfil)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.campos[*].campo", hasItem("perfil")));
        }
    }

    @Test
    void dadosInvalidosListamOsCampos() throws Exception {
        Map<String, Object> corpo = cadastro("invalido", "CLIENTE");
        corpo.put("senha", "fraca");
        corpo.put("telefone", "123");
        corpo.put("aceiteTermos", false);

        mvc.perform(comCorpo(post("/api/auth/register"), null, corpo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos[*].campo", hasItem("email")))
                .andExpect(jsonPath("$.campos[*].campo", hasItem("senha")))
                .andExpect(jsonPath("$.campos[*].campo", hasItem("telefone")))
                .andExpect(jsonPath("$.campos[*].campo", hasItem("aceiteTermos")));
    }

    @Test
    void corpoMalFormadoResponde400() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("{\"perfil\": \"XPTO\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loginComMensagemGenericaParaSenhaErradaEmailInexistenteEContaInativa() throws Exception {
        Usuario ana = dados.usuario("Ana", Role.CLIENTE);
        login(ana.getEmail().toUpperCase(), Dados.SENHA);

        mvc.perform(comCorpo(post("/api/auth/login"), null, Map.of("email", ana.getEmail(), "senha", "Errada123")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value(containsString("senha")));
        mvc.perform(comCorpo(post("/api/auth/login"), null, Map.of("email", "ninguem@teste.test", "senha", "Errada123")))
                .andExpect(status().isUnauthorized());

        ana.setAtivo(false);
        dados.salvar(ana);
        mvc.perform(comCorpo(post("/api/auth/login"), null, Map.of("email", ana.getEmail(), "senha", Dados.SENHA)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void cincoFalhasBloqueiamOLoginPor15Minutos() throws Exception {
        Usuario bia = dados.usuario("Bia", Role.CLIENTE);
        for (int i = 0; i < 5; i++) {
            mvc.perform(comCorpo(post("/api/auth/login"), null, Map.of("email", bia.getEmail(), "senha", "Errada123")))
                    .andExpect(status().isUnauthorized());
        }

        mvc.perform(comCorpo(post("/api/auth/login"), null, Map.of("email", bia.getEmail(), "senha", Dados.SENHA)))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "900"));

        relogio.avancar(Duration.ofMinutes(15));
        login(bia.getEmail(), Dados.SENHA);
    }

    @Test
    void tokenAusenteInvalidoExpiradoOuDeContaDesativadaResponde401() throws Exception {
        Usuario caio = dados.usuario("Caio", Role.CLIENTE);
        String token = dados.token(caio);

        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer abc.def.ghi"))
                .andExpect(status().isUnauthorized());

        relogio.avancar(Duration.ofDays(7).plusMinutes(2)); // validade no perfil de teste + tolerância de 60 s
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());

        relogio.definir(INICIO);
        caio.setAtivo(false);
        dados.salvar(caio);
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void trocaDeSenha() throws Exception {
        Usuario davi = dados.usuario("Davi", Role.CLIENTE);
        String token = dados.token(davi);

        mvc.perform(comCorpo(patch("/api/auth/senha"), token, Map.of("senhaAtual", "Errada123", "novaSenha", "NovaSenha9")))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(comCorpo(patch("/api/auth/senha"), token, Map.of("senhaAtual", Dados.SENHA, "novaSenha", Dados.SENHA)))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(comCorpo(patch("/api/auth/senha"), token, Map.of("senhaAtual", Dados.SENHA, "novaSenha", "curta")))
                .andExpect(status().isBadRequest());
        mvc.perform(comCorpo(patch("/api/auth/senha"), token, Map.of("senhaAtual", Dados.SENHA, "novaSenha", "NovaSenha9")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());

        login(davi.getEmail(), "NovaSenha9");
    }

    @Test
    void senhaProvisoriaSoPermiteConsultarOPerfilETrocarASenha() throws Exception {
        Usuario eva = dados.usuario("Eva", Role.CLIENTE);
        eva.setDeveAlterarSenha(true);
        dados.salvar(eva);
        String token = dados.token(eva);

        mvc.perform(get("/api/agendamentos").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("SENHA_PROVISORIA"));
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deveAlterarSenha").value(true));

        String novo = trocarSenha(token, Map.of("senhaAtual", Dados.SENHA, "novaSenha", "Definitiva1"));

        mvc.perform(get("/api/agendamentos").header("Authorization", "Bearer " + novo))
                .andExpect(status().isOk());
    }

    @Test
    void contaCriadaPorTerceiroAceitaOsTermosNoPrimeiroAcesso() throws Exception {
        Usuario gil = dados.usuario("Gil", Role.BARBEIRO);
        gil.setDeveAlterarSenha(true);
        dados.salvar(gil);
        String token = dados.token(gil);
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.termosAceitos").value(false));

        Map<String, Object> semAceite = new LinkedHashMap<>(Map.of("senhaAtual", Dados.SENHA, "novaSenha", "Definitiva1"));
        mvc.perform(comCorpo(patch("/api/auth/senha"), token, semAceite))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos[0].campo").value("aceiteTermos"));
        semAceite.put("aceiteTermos", false);
        mvc.perform(comCorpo(patch("/api/auth/senha"), token, semAceite))
                .andExpect(status().isBadRequest());
        Usuario recusado = usuarios.findById(gil.getId()).orElseThrow();
        org.assertj.core.api.Assertions.assertThat(recusado.isDeveAlterarSenha()).isTrue();
        org.assertj.core.api.Assertions.assertThat(recusado.getTermosAceitosEm()).isNull();

        semAceite.put("aceiteTermos", true);
        String novo = trocarSenha(token, semAceite);
        Usuario aceito = usuarios.findById(gil.getId()).orElseThrow();
        org.assertj.core.api.Assertions.assertThat(aceito.getTermosAceitosEm()).isEqualTo(relogio.instant());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + novo))
                .andExpect(jsonPath("$.termosAceitos").value(true))
                .andExpect(jsonPath("$.deveAlterarSenha").value(false));

        // quem já aceitou não precisa marcar de novo, e o registro original não muda
        relogio.avancar(Duration.ofMinutes(1));
        trocarSenha(novo, Map.of("senhaAtual", "Definitiva1", "novaSenha", "Definitiva2"));
        org.assertj.core.api.Assertions.assertThat(usuarios.findById(gil.getId()).orElseThrow().getTermosAceitosEm())
                .isEqualTo(aceito.getTermosAceitosEm());
    }

    @Test
    void trocaDeSenhaDerrubaAsOutrasSessoesEMantemAAtualComTokenNovo() throws Exception {
        Usuario helena = dados.usuario("Helena", Role.CLIENTE);
        String celular = dados.token(helena);     // sessão esquecida em outro aparelho
        String notebook = dados.token(helena);    // sessão em que ela troca a senha
        relogio.avancar(Duration.ofMinutes(1));

        String novo = trocarSenha(notebook, Map.of("senhaAtual", Dados.SENHA, "novaSenha", "OutraSenha7"));

        for (String antigo : new String[] {celular, notebook}) {
            mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + antigo))
                    .andExpect(status().isUnauthorized());
        }
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + novo))
                .andExpect(status().isOk());
        org.assertj.core.api.Assertions.assertThat(usuarios.findById(helena.getId()).orElseThrow().getSenhaAlteradaEm())
                .isEqualTo(relogio.instant());
    }

    @Test
    void senhaProvisoriaDefinidaPeloAdminDerrubaAsSessoesAbertas() throws Exception {
        Usuario igor = dados.usuario("Igor", Role.CLIENTE);
        String sessao = dados.token(igor);
        String admin = dados.token(dados.usuario("Admin", Role.ADMIN));
        relogio.avancar(Duration.ofMinutes(1));

        mvc.perform(comCorpo(patch("/api/usuarios/" + igor.getId() + "/senha-provisoria"), admin,
                        Map.of("senhaProvisoria", "Provisoria9")))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + sessao))
                .andExpect(status().isUnauthorized());
        login(igor.getEmail(), "Provisoria9");
    }

    private String trocarSenha(String token, Map<String, ?> corpo) throws Exception {
        String resposta = mvc.perform(comCorpo(patch("/api/auth/senha"), token, corpo))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(resposta).get("token").asText();
    }
}
