package com.lotty.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = FlagValueValidator.class)
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidFeatureFlagValue {
    String message() default "Значение (defaultValue) не соответствует указанному типу (type)";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
