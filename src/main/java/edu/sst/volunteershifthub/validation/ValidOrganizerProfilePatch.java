package edu.sst.volunteershifthub.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Constraint(validatedBy = OrganizerProfilePatchValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidOrganizerProfilePatch {

    String message() default "Invalid patch request";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
