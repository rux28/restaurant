package ro.upt.ssd.restaurant.validator;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.RetentionPolicy.RUNTIME;

@Constraint(validatedBy = {PhoneNumberValidator.class})
@Target(ElementType.FIELD)
@Retention(RUNTIME)
public @interface ValidPhoneNumber {
    String message() default "Wrong phone number format";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
