package com.barberconnect.exception;

import org.springframework.security.access.AccessDeniedException;

/**
 * Sem permissão sobre o recurso (papel ou propriedade, anti-IDOR).
 * Estende AccessDeniedException para que o Spring Security responda 401 a anônimos e 403 a autenticados.
 */
public class AcessoNegadoException extends AccessDeniedException {

    public AcessoNegadoException(String detalhe) {
        super(detalhe);
    }
}
