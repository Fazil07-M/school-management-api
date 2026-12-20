package az.iktex.organization.structure.testders.dto.request;

import az.iktex.organization.structure.testders.enums.ValidationMessage;
import az.iktex.organization.structure.testders.validation.StrongPassword;
import jakarta.validation.constraints.NotBlank;

public record ChangePasswordRequest(
        @NotBlank(message = ValidationMessage.Keys.REQUIRED)
        String oldPassword,

        @NotBlank(message = ValidationMessage.Keys.REQUIRED)
        @StrongPassword(message = ValidationMessage.Keys.PASSWORD_STRONG)
        String newPassword
) {
    @Override
    public String toString() {
        return "ChangePasswordRequest[oldPassword=***, newPassword=***]";
    }
}