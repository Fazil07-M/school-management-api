package az.iktex.organization.structure.testders.dto.request;

import az.iktex.organization.structure.testders.enums.ValidationMessage;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AuthorRequest(
        @NotBlank(message = ValidationMessage.Keys.REQUIRED)
        @Size(max = 100, message = ValidationMessage.Keys.SIZE_MAX)
        String name,

        @NotBlank(message = ValidationMessage.Keys.REQUIRED)
        @Size(max = 100, message = ValidationMessage.Keys.SIZE_MAX)
        String surname,

        @NotBlank(message = ValidationMessage.Keys.REQUIRED)
        @Size(max = 100, message = ValidationMessage.Keys.SIZE_MAX)
        String country
) {
}