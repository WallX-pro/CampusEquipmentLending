package edu.sst.campusequipmentlending.dto;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class NoExplicitNullsValidator implements ConstraintValidator<NoExplicitNulls, PatchBody> {

    @Override
    public boolean isValid(PatchBody body, ConstraintValidatorContext context) {
        if (body == null || body.explicitNulls().isEmpty()) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        for (String field : body.explicitNulls()) {
            context.buildConstraintViolationWithTemplate("must not be null")
                    .addPropertyNode(field)
                    .addConstraintViolation();
        }
        return false;
    }
}
