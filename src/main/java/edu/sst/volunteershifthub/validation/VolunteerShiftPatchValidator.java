package edu.sst.volunteershifthub.validation;

import edu.sst.volunteershifthub.dto.VolunteerShiftPatchRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class VolunteerShiftPatchValidator
        implements ConstraintValidator<ValidVolunteerShiftPatch, VolunteerShiftPatchRequest> {

    @Override
    public boolean isValid(VolunteerShiftPatchRequest request, ConstraintValidatorContext context) {
        if (request == null) {
            return true;
        }
        boolean valid = true;
        if (request.isTitlePresent() && request.getTitle() == null) {
            addViolation(context, "title", "must not be null");
            valid = false;
        }
        if (request.isDescriptionPresent() && request.getDescription() == null) {
            addViolation(context, "description", "must not be null");
            valid = false;
        }
        if (request.isCauseTagsPresent() && request.getCauseTags() == null) {
            addViolation(context, "causeTags", "must not be null");
            valid = false;
        }
        if (request.isOwnerIdPresent() && request.getOwnerId() == null) {
            addViolation(context, "ownerId", "must not be null");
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
