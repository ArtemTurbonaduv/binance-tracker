package org.example.binancetracker.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.constraintvalidation.SupportedValidationTarget;
import jakarta.validation.constraintvalidation.ValidationTarget;

import java.time.Instant;

@SupportedValidationTarget(ValidationTarget.PARAMETERS)
public class DateRangeParametersValidator implements ConstraintValidator<ValidDateRange, Object[]> {

    private int fromIndex;
    private int toIndex;

    @Override
    public void initialize(ValidDateRange constraintAnnotation) {
        this.fromIndex = constraintAnnotation.fromIndex();
        this.toIndex = constraintAnnotation.toIndex();
    }

    @Override
    public boolean isValid(Object[] parameters, ConstraintValidatorContext context) {
        if (parameters == null || parameters.length <= Math.max(fromIndex, toIndex)) {
            return true;
        }
        Object fromObj = parameters[fromIndex];
        Object toObj = parameters[toIndex];

        if (!(fromObj instanceof Instant from) || !(toObj instanceof Instant to)) {
            return true;
        }

        return !from.isAfter(to);
    }
}
