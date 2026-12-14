package com.barberconnect.support;

import com.barberconnect.model.Agendamento;
import com.barberconnect.model.Barbearia;
import com.barberconnect.model.Barbeiro;
import com.barberconnect.model.Disponibilidade;
import com.barberconnect.model.HorarioFuncionamento;
import com.barberconnect.model.Role;
import com.barberconnect.model.Servico;
import com.barberconnect.model.TipoDisponibilidade;
import com.barberconnect.model.Usuario;
import com.barberconnect.repository.AgendamentoRepository;
import com.barberconnect.repository.BarbeariaRepository;
import com.barberconnect.repository.BarbeiroRepository;
import com.barberconnect.repository.DisponibilidadeRepository;
import com.barberconnect.repository.HorarioFuncionamentoRepository;
import com.barberconnect.repository.ServicoRepository;
import com.barberconnect.repository.UsuarioRepository;
import com.barberconnect.security.TokenService;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Monta dados de teste diretamente pelos repositórios (rápido e independente da API sob teste). */
@Component
public class Dados {

    public static final String SENHA = "Senha123";

    private final AtomicInteger sequencia = new AtomicInteger();
    private final UsuarioRepository usuarios;
    private final BarbeariaRepository barbearias;
    private final ServicoRepository servicos;
    private final BarbeiroRepository barbeiros;
    private final HorarioFuncionamentoRepository horarios;
    private final AgendamentoRepository agendamentos;
    private final DisponibilidadeRepository disponibilidades;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    public Dados(UsuarioRepository usuarios, BarbeariaRepository barbearias, ServicoRepository servicos,
                 BarbeiroRepository barbeiros, HorarioFuncionamentoRepository horarios,
                 AgendamentoRepository agendamentos, DisponibilidadeRepository disponibilidades,
                 PasswordEncoder passwordEncoder, TokenService tokenService) {
        this.usuarios = usuarios;
        this.barbearias = barbearias;
        this.servicos = servicos;
        this.barbeiros = barbeiros;
        this.horarios = horarios;
        this.agendamentos = agendamentos;
        this.disponibilidades = disponibilidades;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    /** Barbeiros e administradores são criados por terceiros e ainda não aceitaram os termos. */
    public static final Instant ACEITE_DOS_TERMOS = Instant.parse("2026-01-05T12:00:00Z");

    public Usuario usuario(String nome, Role role) {
        String base = Normalizer.normalize(nome, Normalizer.Form.NFD).replaceAll("[^A-Za-z]", "").toLowerCase(Locale.ROOT);
        String email = base + sequencia.incrementAndGet() + "@teste.test";
        Usuario usuario = new Usuario(nome, email, passwordEncoder.encode(SENHA), "11987654321", role);
        if (role == Role.CLIENTE || role == Role.PROPRIETARIO) {
            usuario.setTermosAceitosEm(ACEITE_DOS_TERMOS); // vêm do cadastro público, que exige o aceite (RN04)
        }
        return usuarios.save(usuario);
    }

    public Usuario salvar(Usuario usuario) {
        return usuarios.save(usuario);
    }

    public String token(Usuario usuario) {
        return tokenService.emitir(usuario).token();
    }

    public Barbearia barbearia(Usuario dono, String nome, String cidade, String bairro) {
        Barbearia b = new Barbearia(dono);
        b.setNome(nome);
        b.setTelefone("1133334444");
        b.setEndereco("Rua das Tesouras");
        b.setNumero("100");
        b.setBairro(bairro);
        b.setCidade(cidade);
        b.setEstado("SP");
        b.setCep("01001000");
        return barbearias.save(b);
    }

    public Barbearia salvar(Barbearia barbearia) {
        return barbearias.save(barbearia);
    }

    public Servico servico(Barbearia barbearia, String nome, String preco, int duracaoMinutos) {
        Servico s = new Servico(barbearia);
        s.setNome(nome);
        s.setPreco(new BigDecimal(preco));
        s.setDuracaoMinutos(duracaoMinutos);
        return servicos.save(s);
    }

    public Servico salvar(Servico servico) {
        return servicos.save(servico);
    }

    public Barbeiro barbeiro(Usuario usuario, Barbearia barbearia, Servico... executa) {
        Barbeiro b = new Barbeiro(usuario, barbearia);
        b.getServicos().addAll(List.of(executa));
        return barbeiros.save(b);
    }

    public Barbeiro salvar(Barbeiro barbeiro) {
        return barbeiros.save(barbeiro);
    }

    public HorarioFuncionamento horario(Barbearia barbearia, int diaSemana, String abertura, String fechamento,
                                        String intervaloInicio, String intervaloFim) {
        HorarioFuncionamento h = new HorarioFuncionamento(barbearia, diaSemana);
        h.setHoraAbertura(LocalTime.parse(abertura));
        h.setHoraFechamento(LocalTime.parse(fechamento));
        h.setIntervaloInicio(intervaloInicio == null ? null : LocalTime.parse(intervaloInicio));
        h.setIntervaloFim(intervaloFim == null ? null : LocalTime.parse(intervaloFim));
        return horarios.save(h);
    }

    /** Segunda a sábado, 09:00–18:00, almoço 12:00–13:00; domingo fechado. */
    public void semanaPadrao(Barbearia barbearia) {
        for (int dia = 1; dia <= 6; dia++) {
            horario(barbearia, dia, "09:00", "18:00", "12:00", "13:00");
        }
    }

    /** Grava direto no banco, sem as regras de reserva (útil para montar passado e conflitos). */
    public Agendamento agendamento(Usuario cliente, Barbeiro barbeiro, Servico servico, LocalDate data, String inicio) {
        return agendamentos.save(new Agendamento(cliente, barbeiro, servico, data, LocalTime.parse(inicio), null));
    }

    public Agendamento salvar(Agendamento agendamento) {
        return agendamentos.save(agendamento);
    }

    public Disponibilidade bloqueio(Barbeiro barbeiro, LocalDate data, String inicio, String fim, Usuario criador) {
        return disponibilidades.save(new Disponibilidade(barbeiro, data, TipoDisponibilidade.BLOQUEIO,
                LocalTime.parse(inicio), LocalTime.parse(fim), "Compromisso", criador));
    }

    public Disponibilidade folga(Barbeiro barbeiro, LocalDate data, Usuario criador) {
        return disponibilidades.save(new Disponibilidade(barbeiro, data, TipoDisponibilidade.FOLGA, null, null,
                null, criador));
    }

    /** Cenário padrão: uma barbearia agendável com dono, barbeiro, dois serviços, dois clientes e um ADMIN. */
    public Cenario cenario() {
        Usuario dono = usuario("Dona Teste", Role.PROPRIETARIO);
        Barbearia barbearia = barbearia(dono, "Navalha de Teste", "São Paulo", "Centro");
        semanaPadrao(barbearia);
        Servico corte = servico(barbearia, "Corte masculino", "50.00", 30);
        Servico barba = servico(barbearia, "Barba", "35.00", 45);
        Usuario usuarioBarbeiro = usuario("Bruno Barbeiro", Role.BARBEIRO);
        Barbeiro barbeiro = barbeiro(usuarioBarbeiro, barbearia, corte, barba);
        Usuario cliente = usuario("Carla Cliente", Role.CLIENTE);
        Usuario outroCliente = usuario("Otávio Cliente", Role.CLIENTE);
        Usuario admin = usuario("Ana Admin", Role.ADMIN);
        return new Cenario(dono, token(dono), barbearia, corte, barba, usuarioBarbeiro, token(usuarioBarbeiro),
                barbeiro, cliente, token(cliente), outroCliente, token(outroCliente), admin, token(admin));
    }

    public record Cenario(Usuario dono, String tokenDono, Barbearia barbearia, Servico corte, Servico barba,
                          Usuario usuarioBarbeiro, String tokenBarbeiro, Barbeiro barbeiro,
                          Usuario cliente, String tokenCliente, Usuario outroCliente, String tokenOutroCliente,
                          Usuario admin, String tokenAdmin) {
    }
}
