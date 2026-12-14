package com.barberconnect.exception;

import org.springframework.http.HttpStatus;

/** 409: conflito com o estado atual (horário ocupado, duplicidade, transição inválida...). */
public class ConflitoException extends ApiException {

    public ConflitoException(String detalhe) {
        super(HttpStatus.CONFLICT, "Conflito", detalhe);
    }
}
