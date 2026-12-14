package com.barberconnect.exception;

import org.springframework.http.HttpStatus;

/** 429: excesso de tentativas; o handler devolve o cabeçalho Retry-After. */
public class MuitasTentativasException extends ApiException {

    private final long segundosParaNovaTentativa;

    public MuitasTentativasException(long segundosParaNovaTentativa) {
        super(HttpStatus.TOO_MANY_REQUESTS, "Muitas tentativas",
                "Muitas tentativas em pouco tempo. Aguarde alguns minutos e tente novamente.");
        this.segundosParaNovaTentativa = segundosParaNovaTentativa;
    }

    public long getSegundosParaNovaTentativa() { return segundosParaNovaTentativa; }
}
