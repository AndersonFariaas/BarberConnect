package com.barberconnect.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Validação de classe para expedientes (RN19): abertura &lt; fechamento e, havendo intervalo,
 * abertura &lt; início &lt; fim &lt; fechamento. A implementação fica no próprio DTO.
 */
@Documented
@Constraint(validatedBy = HorarioCoerenteValidador.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface HorarioCoerente {
    String message() default "horário incoerente";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
