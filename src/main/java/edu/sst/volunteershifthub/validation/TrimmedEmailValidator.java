package edu.sst.volunteershifthub.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.regex.Pattern;

public class TrimmedEmailValidator implements ConstraintValidator<TrimmedEmail, String> {

    public static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private int max;

    @Override
    public void initialize(TrimmedEmail annotation) {
        this.max = annotation.max();
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return false;
        }
        if (trimmed.length() > max) {
            return false;
        }
        return EMAIL_PATTERN.matcher(trimmed).matches();
    }
}
