package edu.sst.volunteershifthub.validation;

import edu.sst.volunteershifthub.dto.OrganizerProfilePatchRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class OrganizerProfilePatchValidator
        implements ConstraintValidator<ValidOrganizerProfilePatch, OrganizerProfilePatchRequest> {

    @Override
    public boolean isValid(OrganizerProfilePatchRequest request, ConstraintValidatorContext context) {
        if (request == null) {
            return true;
        }
        boolean valid = true;
        if (request.isNamePresent() && request.getName() == null) {
            addViolation(context, "name", "must not be null");
            valid = false;
        }
        if (request.isEmailPresent() && request.getEmail() == null) {
            addViolation(context, "email", "must not be null");
            valid = false;
        }
        if (request.isMissionPresent() && request.getMission() == null) {
            addViolation(context, "mission", "must not be null");
            valid = false;
        }
        if (request.isCausesPresent() && request.getCauses() == null) {
            addViolation(context, "causes", "must not be null");
            valid = false;
        }
        if (!valid) {
            context.disableDefaultConstraintViolation();
        }
        return valid;
    }

    private void addViolation(ConstraintValidatorContext context, String field, String message) {
        context.buildConstraintViolationWithTemplate(message)
                .addPropertyNode(field)
                .addConstraintViolation();
    }
}
