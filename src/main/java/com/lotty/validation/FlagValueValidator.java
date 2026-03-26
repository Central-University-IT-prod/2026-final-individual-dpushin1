package com.lotty.validation;

import com.lotty.dto.CreateFeatureFlagRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class FlagValueValidator
        implements ConstraintValidator<ValidFeatureFlagValue, CreateFeatureFlagRequest> {
    @Override
    public boolean isValid(CreateFeatureFlagRequest request, ConstraintValidatorContext context) {
        if (request.getType() == null || request.getDefaultValue() == null) {
            return true;
        }

        Object value = request.getDefaultValue();
        boolean isValid = false;

        switch (request.getType()) {
            case NUMBER -> isValid = (value instanceof Number);
            case BOOLEAN -> isValid = (value instanceof Boolean);
            case STRING -> isValid = (value instanceof String);
        }

        if (!isValid) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(
                            "Значение не соответствует типу " + request.getType())
                    .addPropertyNode("defaultValue")
                    .addConstraintViolation();
        }

        return isValid;
    }
}
