package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.dto.response.AuthResponse;
import az.iktex.organization.structure.testders.entity.Account;
import az.iktex.organization.structure.testders.entity.AuthToken;
import az.iktex.organization.structure.testders.enums.TokenType;
import az.iktex.organization.structure.testders.jwt.IssuedToken;
import az.iktex.organization.structure.testders.jwt.JwtProperties;
import az.iktex.organization.structure.testders.jwt.JwtService;
import az.iktex.organization.structure.testders.repository.AuthTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TokenService {

    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final AuthTokenRepository authTokenRepository;

    @Transactional
    public AuthResponse issuePair(Account account, String sessionId) {
        IssuedToken access = jwtService.generate(account, TokenType.ACCESS, sessionId);
        IssuedToken refresh = jwtService.generate(account, TokenType.REFRESH, sessionId);

        authTokenRepository.save(toEntity(access, account, sessionId));
        authTokenRepository.save(toEntity(refresh, account, sessionId));

        return new AuthResponse(
                "Bearer",
                access.value(),
                jwtProperties.accessTokenTtl().toSeconds(),
                refresh.value(),
                jwtProperties.refreshTokenTtl().toSeconds()
        );
    }

    private AuthToken toEntity(IssuedToken token, Account account, String sessionId) {
        return AuthToken.builder()
                .jti(token.jti())
                .sessionId(sessionId)
                .tokenType(token.type())
                .account(account)
                .issuedAt(token.issuedAt())
                .expiresAt(token.expiresAt())
                .revoked(false)
                .build();
    }
}