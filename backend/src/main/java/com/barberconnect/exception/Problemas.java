package com.barberconnect.exception;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;

/** Fábrica de respostas de erro no formato RFC 9457, usada pelo handler global e pelos filtros. */
@Component
public class Problemas {

    private static final Map<Integer, String> TITULOS = Map.ofEntries(
            Map.entry(400, "Requisição inválida"),
            Map.entry(401, "Não autenticado"),
            Map.entry(403, "Acesso negado"),
            Map.entry(404, "Recurso não encontrado"),
            Map.entry(405, "Método não permitido"),
            Map.entry(406, "Formato não aceito"),
            Map.entry(409, "Conflito"),
            Map.entry(413, "Arquivo muito grande"),
            Map.entry(415, "Tipo de conteúdo não suportado"),
            Map.entry(422, "Regra de negócio violada"),
            Map.entry(429, "Muitas tentativas"),
            Map.entry(500, "Erro interno"));

    private final Clock clock;
    private final ObjectMapper objectMapper;

    public Problemas(Clock clock, ObjectMapper objectMapper) {
        this.clock = clock;
        this.objectMapper = objectMapper;
    }

    public static String tituloPadrao(HttpStatusCode status) {
        return TITULOS.getOrDefault(status.value(), "Erro");
    }

    public ProblemDetail criar(HttpStatusCode status, String titulo, String detalhe, String caminho) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalhe);
        problema.setTitle(titulo != null ? titulo : tituloPadrao(status));
        completar(problema, caminho);
        return problema;
    }

    /** Acrescenta instance e timestamp (no fuso de São Paulo) a um ProblemDetail existente. */
    public void completar(ProblemDetail problema, String caminho) {
        if (problema.getInstance() == null && caminho != null) {
            problema.setInstance(URI.create(caminho));
        }
        if (problema.getProperties() == null || !problema.getProperties().containsKey("timestamp")) {
            problema.setProperty("timestamp",
                    OffsetDateTime.now(clock).withNano(0).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));
        }
    }

    /** Escreve o erro diretamente na resposta (para filtros e handlers do Spring Security). */
    public void escrever(HttpServletResponse resposta, HttpStatus status, String detalhe, String caminho,
                         Map<String, Object> extras) throws IOException {
        ProblemDetail problema = criar(status, null, detalhe, caminho);
        extras.forEach(problema::setProperty);
        resposta.setStatus(status.value());
        resposta.setCharacterEncoding("UTF-8");
        resposta.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        objectMapper.writeValue(resposta.getOutputStream(), problema);
    }
}
