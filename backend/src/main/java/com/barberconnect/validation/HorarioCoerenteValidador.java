package com.barberconnect.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.time.LocalTime;

public class HorarioCoerenteValidador implements ConstraintValidator<HorarioCoerente, Expediente> {

    @Override
    public boolean isValid(Expediente e, ConstraintValidatorContext contexto) {
        if (e == null || e.horaAbertura() == null || e.horaFechamento() == null) {
            return true; // @NotNull dos campos cuida disso
        }
        contexto.disableDefaultConstraintViolation();
        if (!e.horaAbertura().isBefore(e.horaFechamento())) {
            return erro(contexto, "horaFechamento", "deve ser depois da abertura");
        }
        LocalTime inicio = e.intervaloInicio();
        LocalTime fim = e.intervaloFim();
        if (inicio == null && fim == null) {
            return true;
        }
        if (inicio == null || fim == null) {
            return erro(contexto, inicio == null ? "intervaloInicio" : "intervaloFim",
                    "informe o início e o fim do intervalo, ou nenhum dos dois");
        }
        if (!e.horaAbertura().isBefore(inicio)) {
            return erro(contexto, "intervaloInicio", "deve ser depois da abertura");
        }
        if (!inicio.isBefore(fim)) {
            return erro(contexto, "intervaloFim", "deve ser depois do início do intervalo");
        }
        if (!fim.isBefore(e.horaFechamento())) {
            return erro(contexto, "intervaloFim", "deve ser antes do fechamento");
        }
        return true;
    }

    private static boolean erro(ConstraintValidatorContext contexto, String campo, String mensagem) {
        contexto.buildConstraintViolationWithTemplate(mensagem).addPropertyNode(campo).addConstraintViolation();
        return false;
    }
}
