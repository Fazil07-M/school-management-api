package az.iktex.organization.structure.testders.dto.request;

import az.iktex.organization.structure.testders.enums.ValidationMessage;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record EmployeeTransferRequest(
        @NotNull(message = ValidationMessage.Keys.REQUIRED)
        @Positive(message = ValidationMessage.Keys.POSITIVE)
        Long departmentId,

        @NotNull(message = ValidationMessage.Keys.REQUIRED)
        @DecimalMin(value = "0.0", inclusive = true, message = ValidationMessage.Keys.NOT_NEGATIVE)
        @Digits(integer = 3, fraction = 2, message = ValidationMessage.Keys.DIGITS)
        BigDecimal raisePercent
) {
}