package az.iktex.organization.structure.testders.jwt;

import az.iktex.organization.structure.testders.enums.TokenType;
import java.time.Instant;

public record IssuedToken(
        String value,
        String jti,
        TokenType type,
        Instant issuedAt,
        Instant expiresAt
) {}