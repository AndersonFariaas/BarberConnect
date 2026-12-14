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
import java.nio.charset.StandardCharsets;

/**
 * RN02: 8 a 72 caracteres, com pelo menos uma letra e um número. Também limita a 72 bytes em
 * UTF-8, porque o BCrypt ignora (ou recusa) o que passa disso.
 */
@Documented
@Constraint(validatedBy = SenhaForte.Validador.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface SenhaForte {
    String message() default "deve ter de 8 a 72 caracteres, com pelo menos uma letra e um número";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};

    int MAXIMO_BYTES = 72;

    class Validador implements ConstraintValidator<SenhaForte, String> {
        @Override
        public boolean isValid(String valor, ConstraintValidatorContext contexto) {
            if (valor == null) {
                return true;
            }
            return valor.length() >= 8
                    && valor.getBytes(StandardCharsets.UTF_8).length <= MAXIMO_BYTES
                    && valor.chars().anyMatch(Character::isLetter)
                    && valor.chars().anyMatch(Character::isDigit);
        }
    }
}
