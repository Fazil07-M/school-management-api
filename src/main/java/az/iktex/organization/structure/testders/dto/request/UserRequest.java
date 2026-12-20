package az.iktex.organization.structure.testders.dto.request;

import az.iktex.organization.structure.testders.entity.Gender;
import az.iktex.organization.structure.testders.enums.ValidationMessage;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UserRequest(
        @NotBlank(message = ValidationMessage.Keys.REQUIRED)
        @Size(max = 100, message = ValidationMessage.Keys.SIZE_MAX)
        String name,

        @NotBlank(message = ValidationMessage.Keys.REQUIRED)
        @Size(max = 100, message = ValidationMessage.Keys.SIZE_MAX)
        String surname,

        @NotBlank(message = ValidationMessage.Keys.REQUIRED)
        @Email(message = ValidationMessage.Keys.EMAIL)
        @Size(max = 150, message = ValidationMessage.Keys.SIZE_MAX)
        String email,

        @NotNull(message = ValidationMessage.Keys.REQUIRED)
        Gender gender
) {
}