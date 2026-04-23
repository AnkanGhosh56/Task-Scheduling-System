package com.infosys.trtservice.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Target({ ElementType.TYPE })
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = AtLeastOneNotBlankValidator.class)
@Documented
public @interface AtLeastOneNotBlank {
    String message() default "At least one field must be non-blank";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};

    String[] fieldNames();
}
