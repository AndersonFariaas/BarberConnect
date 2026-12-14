package com.barberconnect.exception;

import org.springframework.http.HttpStatus;

/** 404: recurso inexistente ou não visível para o perfil. */
public class RecursoNaoEncontradoException extends ApiException {

    public RecursoNaoEncontradoException(String detalhe) {
        super(HttpStatus.NOT_FOUND, "Recurso não encontrado", detalhe);
    }
}
