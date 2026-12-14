package com.barberconnect.exception;

import org.springframework.http.HttpStatus;

/** 422: a entrada viola uma regra de negócio (data passada, fora do expediente, prazo...). */
public class RegraNegocioException extends ApiException {

    public RegraNegocioException(String detalhe) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, "Regra de negócio violada", detalhe);
    }
}
