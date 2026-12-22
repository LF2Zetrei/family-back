package eu.bylucas.family_recipes.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Size(min = 2, max = 100)
@Pattern(regexp = "^\\p{L}+(?:[ '’-]\\p{L}+)*$")
@Constraint(validatedBy = {})
@ReportAsSingleViolation
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidName {
  String message() default
      "Name must be 2 to 100 characters long and contain only letters, separated by a single"
          + " space, hyphen or apostrophe.";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};
}
