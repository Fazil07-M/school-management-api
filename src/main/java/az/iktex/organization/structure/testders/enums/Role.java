package az.iktex.organization.structure.testders.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

@Getter
@RequiredArgsConstructor
public enum Role {
    ADMIN(1),
    MANAGER(2),
    USER(3);

    private final Integer dbCode;

    public static Role findByDbCode(Integer dbCode) {
        return Arrays.stream(values())
                .filter(role -> role.dbCode.equals(dbCode))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown Role dbCode: " + dbCode));
    }
}