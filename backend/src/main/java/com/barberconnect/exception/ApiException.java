package com.barberconnect.exception;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;

/** Base das exceções de domínio: status HTTP, título e propriedades extras do ProblemDetail. */
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String titulo;
    private final Map<String, Object> propriedades = new LinkedHashMap<>();

    protected ApiException(HttpStatus status, String titulo, String detalhe) {
        super(detalhe);
        this.status = status;
        this.titulo = titulo;
    }

    /** Acrescenta uma propriedade ao corpo do erro (ex.: "quantidade", "codigo"). */
    @SuppressWarnings("unchecked")
    public <T extends ApiException> T com(String nome, Object valor) {
        propriedades.put(nome, valor);
        return (T) this;
    }

    public HttpStatus getStatus() { return status; }
    public String getTitulo() { return titulo; }
    public Map<String, Object> getPropriedades() { return propriedades; }
}
