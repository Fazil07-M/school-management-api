package az.iktex.organization.structure.testders.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.regex.Pattern;

public class AzPhoneNumberValidator implements ConstraintValidator<AzPhoneNumber, String> {

    // +994 + operator kodu (50, 51, 55, 70, 77, 99) + 7 rəqəm
    private static final Pattern AZ_PHONE_PATTERN = Pattern.compile("^\\+994(50|51|55|70|77|99)\\d{7}$");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) {
            // Boşluq yoxlamasını @NotBlank edir
            return true;
        }
        String normalized = value.replaceAll("\\s+", "");
        return AZ_PHONE_PATTERN.matcher(normalized).matches();
    }
}