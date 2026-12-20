package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.dto.response.AuthResponse;
import az.iktex.organization.structure.testders.entity.Account;
import az.iktex.organization.structure.testders.entity.AuthToken;
import az.iktex.organization.structure.testders.enums.Role;
import az.iktex.organization.structure.testders.enums.TokenType;
import az.iktex.organization.structure.testders.jwt.IssuedToken;
import az.iktex.organization.structure.testders.jwt.JwtProperties;
import az.iktex.organization.structure.testders.jwt.JwtService;
import az.iktex.organization.structure.testders.repository.AuthTokenRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TokenServiceTest {

    @Mock
    private JwtService jwtService;

    @Mock
    private JwtProperties jwtProperties;

    @Mock
    private AuthTokenRepository authTokenRepository;

    @InjectMocks
    private TokenService tokenService;

    @Test
    void issuePair_generatesAndSavesBothTokensAndReturnsAuthResponse() {
        Account account = new Account();
        account.setId(1L);
        account.setUsername("fazil");
        account.setRole(Role.USER);

        String sessionId = "session-uuid-123";
        Instant now = Instant.now();
        Instant accessExp = now.plus(Duration.ofMinutes(15));
        Instant refreshExp = now.plus(Duration.ofDays(7));

        IssuedToken accessToken = new IssuedToken("access.jwt.value", "jti-access", TokenType.ACCESS, now, accessExp);
        IssuedToken refreshToken = new IssuedToken("refresh.jwt.value", "jti-refresh", TokenType.REFRESH, now, refreshExp);

        when(jwtService.generate(account, TokenType.ACCESS, sessionId)).thenReturn(accessToken);
        when(jwtService.generate(account, TokenType.REFRESH, sessionId)).thenReturn(refreshToken);
        when(jwtProperties.accessTokenTtl()).thenReturn(Duration.ofMinutes(15));
        when(jwtProperties.refreshTokenTtl()).thenReturn(Duration.ofDays(7));

        AuthResponse response = tokenService.issuePair(account, sessionId);

        assertEquals("Bearer", response.tokenType());
        assertEquals("access.jwt.value", response.accessToken());
        assertEquals(900L, response.accessExpiresIn());
        assertEquals("refresh.jwt.value", response.refreshToken());
        assertEquals(604800L, response.refreshExpiresIn());

        ArgumentCaptor<AuthToken> captor = ArgumentCaptor.forClass(AuthToken.class);
        verify(authTokenRepository, times(2)).save(captor.capture());

        List<AuthToken> savedTokens = captor.getAllValues();

        AuthToken savedAccess = savedTokens.get(0);
        assertEquals("jti-access", savedAccess.getJti());
        assertEquals(sessionId, savedAccess.getSessionId());
        assertEquals(TokenType.ACCESS, savedAccess.getTokenType());
        assertSame(account, savedAccess.getAccount());
        assertEquals(now, savedAccess.getIssuedAt());
        assertEquals(accessExp, savedAccess.getExpiresAt());
        assertFalse(savedAccess.isRevoked());

        AuthToken savedRefresh = savedTokens.get(1);
        assertEquals("jti-refresh", savedRefresh.getJti());
        assertEquals(sessionId, savedRefresh.getSessionId());
        assertEquals(TokenType.REFRESH, savedRefresh.getTokenType());
        assertSame(account, savedRefresh.getAccount());
        assertEquals(now, savedRefresh.getIssuedAt());
        assertEquals(refreshExp, savedRefresh.getExpiresAt());
        assertFalse(savedRefresh.isRevoked());
    }
}