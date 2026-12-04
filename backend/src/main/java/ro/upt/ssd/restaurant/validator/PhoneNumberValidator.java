package ro.upt.ssd.restaurant.validator;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.regex.Pattern;

public class PhoneNumberValidator implements ConstraintValidator<ValidPhoneNumber, String> {
    private static final Pattern PHONE_PATTERN = Pattern.compile("^07\\d{8}$");

    @Override
    public boolean isValid(String phoneNumber, ConstraintValidatorContext constraintValidatorContext) {
        // The phone number is optional: an empty field is valid, a wrong one isn't
        if (phoneNumber == null) {
            return true;
        }
        return PHONE_PATTERN.matcher(phoneNumber).matches();
    }
}
