package com.barberconnect.service;

import com.barberconnect.config.SegurancaProperties;
import com.barberconnect.exception.MuitasTentativasException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Proteção contra força bruta (RN08): 5 falhas de login por e-mail + IP em 15 minutos resultam em 429.
 * Também limita cadastros por IP. Fica em memória: vale para uma única instância (limitação documentada).
 * As chaves cujas tentativas já saíram da janela são apagadas a cada 5 minutos, para a memória não crescer
 * com e-mails inventados.
 */
@Component
public class LimitadorTentativasLogin {

    private final Janela login;
    private final Janela cadastro;

    public LimitadorTentativasLogin(SegurancaProperties seguranca, Clock clock) {
        this.login = new Janela(seguranca.login(), clock);
        this.cadastro = new Janela(seguranca.cadastro(), clock);
    }

    public void verificarLogin(String email, String ip) {
        login.verificar(chave(email, ip));
    }

    public void registrarFalhaLogin(String email, String ip) {
        login.registrar(chave(email, ip));
    }

    public void limparLogin(String email, String ip) {
        login.limpar(chave(email, ip));
    }

    /** Conta toda tentativa de cadastro do IP e recusa quando passa do limite. */
    public void registrarCadastro(String ip) {
        cadastro.verificar(ip);
        cadastro.registrar(ip);
    }

    /** Apaga as chaves sem tentativas dentro da janela. */
    @Scheduled(fixedDelayString = "PT5M", initialDelayString = "PT5M")
    public void descartarExpiradas() {
        login.descartarExpiradas();
        cadastro.descartarExpiradas();
    }

    int chavesEmMemoria() {
        return login.tamanho() + cadastro.tamanho();
    }

    private static String chave(String email, String ip) {
        return (email == null ? "" : email.trim().toLowerCase(Locale.ROOT)) + "|" + ip;
    }

    /** Janela deslizante de tentativas por chave. */
    static final class Janela {

        private final int maximo;
        private final Duration duracao;
        private final Clock clock;
        private final Map<String, Deque<Instant>> tentativas = new ConcurrentHashMap<>();

        Janela(SegurancaProperties.Limite limite, Clock clock) {
            this.maximo = limite.maxTentativas();
            this.duracao = Duration.ofMinutes(limite.janelaMinutos());
            this.clock = clock;
        }

        void verificar(String chave) {
            Deque<Instant> registros = tentativas.get(chave);
            if (registros == null) {
                return;
            }
            synchronized (registros) {
                descartarAntigas(registros);
                if (registros.size() >= maximo) {
                    Instant liberaEm = registros.peekFirst().plus(duracao);
                    long segundos = Math.max(1, Duration.between(clock.instant(), liberaEm).toSeconds());
                    throw new MuitasTentativasException(segundos);
                }
            }
        }

        void registrar(String chave) {
            // compute é atômico por chave: a limpeza periódica não consegue remover a fila no meio do registro
            tentativas.compute(chave, (k, registros) -> {
                Deque<Instant> fila = registros == null ? new ArrayDeque<>() : registros;
                synchronized (fila) {
                    descartarAntigas(fila);
                    fila.addLast(clock.instant());
                }
                return fila;
            });
        }

        void descartarExpiradas() {
            for (String chave : tentativas.keySet()) {
                tentativas.computeIfPresent(chave, (k, registros) -> {
                    synchronized (registros) {
                        descartarAntigas(registros);
                        return registros.isEmpty() ? null : registros;
                    }
                });
            }
        }

        int tamanho() {
            return tentativas.size();
        }

        void limpar(String chave) {
            tentativas.remove(chave);
        }

        private void descartarAntigas(Deque<Instant> registros) {
            Instant limite = clock.instant().minus(duracao);
            while (!registros.isEmpty() && !registros.peekFirst().isAfter(limite)) {
                registros.pollFirst();
            }
        }
    }
}
