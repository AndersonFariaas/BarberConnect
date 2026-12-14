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

/** RN16: duração entre 10 e 240 minutos, em múltiplos de 5. Nulo é válido (use @NotNull junto). */
@Documented
@Constraint(validatedBy = DuracaoServico.Validador.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface DuracaoServico {
    String message() default "deve ser múltiplo de 5 entre 10 e 240";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};

    class Validador implements ConstraintValidator<DuracaoServico, Integer> {
        @Override
        public boolean isValid(Integer valor, ConstraintValidatorContext contexto) {
            return valor == null || (valor >= 10 && valor <= 240 && valor % 5 == 0);
        }
    }
}
