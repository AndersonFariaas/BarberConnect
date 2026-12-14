package com.barberconnect.validation;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.Locale;
import java.util.Set;

/** Sigla de uma das 27 unidades federativas (RN13). Nulo é válido (use @NotBlank junto). */
@Documented
@Constraint(validatedBy = Uf.Validador.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface Uf {
    String message() default "deve ser a sigla de uma UF brasileira";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};

    Set<String> SIGLAS = Set.of("AC", "AL", "AP", "AM", "BA", "CE", "DF", "ES", "GO", "MA", "MT", "MS", "MG", "PA",
            "PB", "PR", "PE", "PI", "RJ", "RN", "RS", "RO", "RR", "SC", "SP", "SE", "TO");

    class Validador implements ConstraintValidator<Uf, String> {
        @Override
        public boolean isValid(String valor, ConstraintValidatorContext contexto) {
            return valor == null || SIGLAS.contains(valor.trim().toUpperCase(Locale.ROOT));
        }
    }
}
