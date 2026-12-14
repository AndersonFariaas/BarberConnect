package com.barberconnect.service;

import com.barberconnect.dto.auth.AlterarSenhaRequest;
import com.barberconnect.dto.auth.AuthResponse;
import com.barberconnect.dto.auth.LoginRequest;
import com.barberconnect.dto.auth.MeResponse;
import com.barberconnect.dto.auth.RegisterRequest;
import com.barberconnect.exception.ApiException;
import com.barberconnect.exception.RegraNegocioException;
import com.barberconnect.exception.RequisicaoInvalidaException;
import com.barberconnect.mapper.UsuarioMapper;
import com.barberconnect.model.Role;
import com.barberconnect.model.Usuario;
import com.barberconnect.repository.UsuarioRepository;
import com.barberconnect.security.TokenService;
import com.barberconnect.validation.Normalizacao;
import com.barberconnect.validation.SenhaForte;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Cadastro, login, dados do usuário logado e troca de senha (RF01–RF06, RN01–RN08). */
@Service
@Transactional
public class AuthService {

    private static final String CREDENCIAIS_INVALIDAS = "E-mail ou senha inválidos.";
    private static final String MENSAGEM_TERMOS = "é preciso aceitar os Termos de Uso e a Política de Privacidade";

    private final UsuarioService usuarioService;
    private final UsuarioRepository usuarios;
    private final BarbeiroService barbeiroService;
    private final TokenService tokenService;
    private final PasswordEncoder passwordEncoder;
    private final LimitadorTentativasLogin limitador;
    private final AutorizacaoService autorizacao;
    private final Clock clock;
    /** Hash usado quando o e-mail não existe, para o tempo de resposta não revelar contas cadastradas. */
    private final String hashFicticio;

    public AuthService(UsuarioService usuarioService, UsuarioRepository usuarios, BarbeiroService barbeiroService,
                       TokenService tokenService, PasswordEncoder passwordEncoder, LimitadorTentativasLogin limitador,
                       AutorizacaoService autorizacao, Clock clock) {
        this.usuarioService = usuarioService;
        this.usuarios = usuarios;
        this.barbeiroService = barbeiroService;
        this.tokenService = tokenService;
        this.passwordEncoder = passwordEncoder;
        this.limitador = limitador;
        this.autorizacao = autorizacao;
        this.clock = clock;
        this.hashFicticio = passwordEncoder.encode("senha-ficticia-para-tempo-constante-1");
    }

    /** RN03: o cadastro público só cria CLIENTE ou PROPRIETARIO. Faz login automático. */
    public AuthResponse cadastrar(RegisterRequest r, String ip) {
        limitador.registrarCadastro(ip);
        if (r.perfil() != Role.CLIENTE && r.perfil() != Role.PROPRIETARIO) {
            throw RequisicaoInvalidaException.campo("perfil", "deve ser CLIENTE ou PROPRIETARIO");
        }
        Usuario usuario = usuarioService.criarConta(r.nome(), r.email(), r.telefone(), r.senha(), r.perfil(), false,
                clock.instant());
        return autenticado(usuario);
    }

    /** Mensagem sempre genérica; 5 falhas por e-mail + IP em 15 minutos → 429 (RN08). */
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest r, String ip) {
        limitador.verificarLogin(r.email(), ip);
        Optional<Usuario> encontrado = usuarios.findByEmail(Normalizacao.email(r.email()));
        boolean senhaConfere = senhaConfere(r.senha(), encontrado.map(Usuario::getSenhaHash).orElse(hashFicticio));
        if (encontrado.isEmpty() || !senhaConfere || !encontrado.get().isAtivo()) {
            limitador.registrarFalhaLogin(r.email(), ip);
            throw new CredenciaisInvalidasException();
        }
        limitador.limparLogin(r.email(), ip);
        return autenticado(encontrado.get());
    }

    @Transactional(readOnly = true)
    public MeResponse me() {
        Usuario usuario = usuarioService.buscarEntidade(autorizacao.usuario().id());
        return new MeResponse(usuario.getId(), usuario.getNome(), usuario.getEmail(), usuario.getTelefone(),
                usuario.getRole(), usuario.isDeveAlterarSenha(), usuario.getTermosAceitosEm() != null,
                barbeiroService.perfisDoUsuario(usuario.getId()));
    }

    /**
     * Troca da própria senha; também conclui o primeiro acesso com senha provisória (RN06). Quem ainda não aceitou os
     * Termos e a Política de Privacidade (conta criada por terceiros) precisa aceitá-los aqui, e o aceite é gravado.
     * Os tokens emitidos antes da troca deixam de valer; a resposta traz um token novo para a sessão atual.
     */
    public AuthResponse alterarSenha(AlterarSenhaRequest r) {
        Usuario usuario = usuarioService.buscarEntidade(autorizacao.usuario().id());
        boolean precisaAceitarTermos = usuario.getTermosAceitosEm() == null;
        if (precisaAceitarTermos && !Boolean.TRUE.equals(r.aceiteTermos())) {
            throw RequisicaoInvalidaException.campo("aceiteTermos", MENSAGEM_TERMOS);
        }
        if (!senhaConfere(r.senhaAtual(), usuario.getSenhaHash())) {
            throw new RegraNegocioException("A senha atual está incorreta.");
        }
        if (r.novaSenha().equals(r.senhaAtual())) {
            throw new RegraNegocioException("A nova senha deve ser diferente da atual.");
        }
        usuario.trocarSenha(passwordEncoder.encode(r.novaSenha()), clock.instant());
        usuario.setDeveAlterarSenha(false);
        if (precisaAceitarTermos) {
            usuario.setTermosAceitosEm(clock.instant());
        }
        // As outras sessões caem (ADR-23); quem trocou a senha continua logado com um token novo.
        return autenticado(usuario);
    }

    private AuthResponse autenticado(Usuario usuario) {
        TokenService.TokenEmitido token = tokenService.emitir(usuario);
        return new AuthResponse(token.token(), token.expiraEm(), UsuarioMapper.toResponse(usuario));
    }

    /** O BCrypt não aceita mais de 72 bytes: senhas maiores simplesmente não conferem. */
    private boolean senhaConfere(String senha, String hash) {
        if (senha.getBytes(StandardCharsets.UTF_8).length > SenhaForte.MAXIMO_BYTES) {
            passwordEncoder.matches("x", hash);
            return false;
        }
        return passwordEncoder.matches(senha, hash);
    }

    /** 401 com mensagem genérica (não revela se o e-mail existe). */
    public static class CredenciaisInvalidasException extends ApiException {
        public CredenciaisInvalidasException() {
            super(HttpStatus.UNAUTHORIZED, "Não autenticado", CREDENCIAIS_INVALIDAS);
        }
    }
}
