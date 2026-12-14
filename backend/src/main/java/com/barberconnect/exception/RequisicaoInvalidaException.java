package com.barberconnect.exception;

import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;

/** 400: entrada inválida detectada fora do Bean Validation (ex.: campo obrigatório condicional). */
public class RequisicaoInvalidaException extends ApiException {

    public RequisicaoInvalidaException(String detalhe) {
        super(HttpStatus.BAD_REQUEST, "Dados inválidos", detalhe);
    }

    public static RequisicaoInvalidaException campo(String campo, String mensagem) {
        return new RequisicaoInvalidaException("Um ou mais campos estão inválidos.")
                .com("campos", List.of(Map.of("campo", campo, "mensagem", mensagem)));
    }
}
