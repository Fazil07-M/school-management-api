package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.dto.request.ChangePasswordRequest;
import az.iktex.organization.structure.testders.dto.request.LoginRequest;
import az.iktex.organization.structure.testders.dto.request.RegisterRequest;
import az.iktex.organization.structure.testders.dto.response.AccountResponse;
import az.iktex.organization.structure.testders.dto.response.AuthResponse;
import az.iktex.organization.structure.testders.dto.response.SessionResponse;
import az.iktex.organization.structure.testders.entity.Account;
import az.iktex.organization.structure.testders.entity.AuthToken;
import az.iktex.organization.structure.testders.entity.TokenBlacklist;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.enums.RevokeReason;
import az.iktex.organization.structure.testders.enums.Role;
import az.iktex.organization.structure.testders.enums.TokenType;
import az.iktex.organization.structure.testders.exception.AlreadyExistsException;
import az.iktex.organization.structure.testders.exception.BusinessException;
import az.iktex.organization.structure.testders.exception.ForbiddenException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.exception.UnauthorizedException;
import az.iktex.organization.structure.testders.jwt.JwtService;
import az.iktex.organization.structure.testders.repository.AccountRepository;
import az.iktex.organization.structure.testders.repository.AuthTokenRepository;
import az.iktex.organization.structure.testders.repository.TokenBlacklistRepository;
import az.iktex.organization.structure.testders.security.AuthPrincipal;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AccountRepository accountRepository;
    @Mock
    private AuthTokenRepository authTokenRepository;
    @Mock
    private TokenBlacklistRepository blacklistRepository;
    @Mock
    private TokenService tokenService;
    @Mock
    private TokenBlacklistService blacklistService;
    @Mock
    private JwtService jwtService;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;

    private Account createAccount(Long id, boolean enabled) {
        return Account.builder()
                .id(id)
                .username("fazil")
                .email("fazil@test.az")
                .password("encoded-pass")
                .role(Role.USER)
                .enabled(enabled)
                .createdAt(Instant.now())
                .build();
    }

    private AuthPrincipal createPrincipal(Long accountId, String sessionId) {
        return new AuthPrincipal(accountId, "fazil", Role.USER, "jti-1", sessionId);
    }

    // --- register ---

    @Test
    void register_success() {
        RegisterRequest req = new RegisterRequest("fazil", "fazil@test.az", "Password123");
        when(accountRepository.existsByUsername("fazil")).thenReturn(false);
        when(accountRepository.existsByEmail("fazil@test.az")).thenReturn(false);
        when(passwordEncoder.encode("Password123")).thenReturn("hashed");
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> {
            Account a = inv.getArgument(0);
            a.setId(1L);
            return a;
        });

        AccountResponse res = authService.register(req);

        assertEquals(1L, res.id());
        assertEquals("fazil", res.username());
        assertEquals("fazil@test.az", res.email());
        assertEquals(Role.USER, res.role());
        assertTrue(res.enabled());
    }

    @Test
    void register_usernameExists_throws() {
        RegisterRequest req = new RegisterRequest("fazil", "fazil@test.az", "Password123");
        when(accountRepository.existsByUsername("fazil")).thenReturn(true);

        AlreadyExistsException ex = assertThrows(AlreadyExistsException.class, () -> authService.register(req));
        assertEquals(ErrorCode.ACCOUNT_USERNAME_EXISTS, ex.getErrorCode());
    }

    @Test
    void register_emailExists_throws() {
        RegisterRequest req = new RegisterRequest("fazil", "fazil@test.az", "Password123");
        when(accountRepository.existsByUsername("fazil")).thenReturn(false);
        when(accountRepository.existsByEmail("fazil@test.az")).thenReturn(true);

        AlreadyExistsException ex = assertThrows(AlreadyExistsException.class, () -> authService.register(req));
        assertEquals(ErrorCode.ACCOUNT_EMAIL_EXISTS, ex.getErrorCode());
    }

    // --- login ---

    @Test
    void login_success() {
        LoginRequest req = new LoginRequest("fazil", "Password123");
        Account account = createAccount(1L, true);
        AuthResponse expected = new AuthResponse("Bearer", "acc", 900, "ref", 604800);

        when(accountRepository.findByUsernameOrEmail("fazil", "fazil")).thenReturn(Optional.of(account));
        when(tokenService.issuePair(eq(account), any(String.class))).thenReturn(expected);

        AuthResponse res = authService.login(req);

        assertEquals(expected, res);
        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
    }

    @Test
    void login_accountNotFound_throws() {
        LoginRequest req = new LoginRequest("fazil", "Password123");
        when(accountRepository.findByUsernameOrEmail("fazil", "fazil")).thenReturn(Optional.empty());

        UnauthorizedException ex = assertThrows(UnauthorizedException.class, () -> authService.login(req));
        assertEquals(ErrorCode.AUTH_BAD_CREDENTIALS, ex.getErrorCode());
    }

    // --- refresh ---

    @Test
    void refresh_expiredJwt_throws() {
        when(jwtService.parse("expired")).thenThrow(mock(ExpiredJwtException.class));

        UnauthorizedException ex = assertThrows(UnauthorizedException.class, () -> authService.refresh("expired"));
        assertEquals(ErrorCode.AUTH_TOKEN_EXPIRED, ex.getErrorCode());
    }

    @Test
    void refresh_invalidJwt_throws() {
        when(jwtService.parse("bad")).thenThrow(new JwtException("invalid"));

        UnauthorizedException ex = assertThrows(UnauthorizedException.class, () -> authService.refresh("bad"));
        assertEquals(ErrorCode.AUTH_TOKEN_INVALID, ex.getErrorCode());
    }

    @Test
    void refresh_typeMismatch_throws() {
        Claims claims = mock(Claims.class);
        when(jwtService.parse("access-tok")).thenReturn(claims);
        when(claims.get("type", String.class)).thenReturn(TokenType.ACCESS.name());

        UnauthorizedException ex = assertThrows(UnauthorizedException.class, () -> authService.refresh("access-tok"));
        assertEquals(ErrorCode.AUTH_TOKEN_TYPE_MISMATCH, ex.getErrorCode());
    }

    @Test
    void refresh_reuseDetected_revokesAllAndThrows() {
        Claims claims = mock(Claims.class);
        when(jwtService.parse("reused")).thenReturn(claims);
        when(claims.get("type", String.class)).thenReturn(TokenType.REFRESH.name());
        when(claims.getId()).thenReturn("jti-old");
        when(claims.get("sid", String.class)).thenReturn("sid-1");

        TokenBlacklist entry = TokenBlacklist.builder()
                .accountId(1L)
                .reason(RevokeReason.REFRESH_ROTATION)
                .build();
        when(blacklistRepository.findByJti("jti-old")).thenReturn(Optional.of(entry));

        UnauthorizedException ex = assertThrows(UnauthorizedException.class, () -> authService.refresh("reused"));
        assertEquals(ErrorCode.AUTH_REFRESH_REUSED, ex.getErrorCode());
        verify(blacklistService).revokeAll(1L, RevokeReason.REFRESH_REUSE_DETECTED);
    }

    @Test
    void refresh_blacklistedOtherReason_throwsRevoked() {
        Claims claims = mock(Claims.class);
        when(jwtService.parse("logged-out")).thenReturn(claims);
        when(claims.get("type", String.class)).thenReturn(TokenType.REFRESH.name());
        when(claims.getId()).thenReturn("jti-out");
        when(claims.get("sid", String.class)).thenReturn("sid-1");

        TokenBlacklist entry = TokenBlacklist.builder()
                .accountId(1L)
                .reason(RevokeReason.LOGOUT)
                .build();
        when(blacklistRepository.findByJti("jti-out")).thenReturn(Optional.of(entry));

        UnauthorizedException ex = assertThrows(UnauthorizedException.class, () -> authService.refresh("logged-out"));
        assertEquals(ErrorCode.AUTH_TOKEN_REVOKED, ex.getErrorCode());
    }

    @Test
    void refresh_accountNotFound_throwsForbidden() {
        Claims claims = mock(Claims.class);
        when(jwtService.parse("valid")).thenReturn(claims);
        when(claims.get("type", String.class)).thenReturn(TokenType.REFRESH.name());
        when(claims.getId()).thenReturn("jti-1");
        when(claims.get("sid", String.class)).thenReturn("sid-1");
        when(claims.getSubject()).thenReturn("fazil");
        when(blacklistRepository.findByJti("jti-1")).thenReturn(Optional.empty());
        when(accountRepository.findByUsername("fazil")).thenReturn(Optional.empty());

        ForbiddenException ex = assertThrows(ForbiddenException.class, () -> authService.refresh("valid"));
        assertEquals(ErrorCode.AUTH_ACCOUNT_DISABLED, ex.getErrorCode());
    }

    @Test
    void refresh_accountDisabled_throwsForbidden() {
        Claims claims = mock(Claims.class);
        Account disabled = createAccount(1L, false);
        when(jwtService.parse("valid")).thenReturn(claims);
        when(claims.get("type", String.class)).thenReturn(TokenType.REFRESH.name());
        when(claims.getId()).thenReturn("jti-1");
        when(claims.get("sid", String.class)).thenReturn("sid-1");
        when(claims.getSubject()).thenReturn("fazil");
        when(blacklistRepository.findByJti("jti-1")).thenReturn(Optional.empty());
        when(accountRepository.findByUsername("fazil")).thenReturn(Optional.of(disabled));

        ForbiddenException ex = assertThrows(ForbiddenException.class, () -> authService.refresh("valid"));
        assertEquals(ErrorCode.AUTH_ACCOUNT_DISABLED, ex.getErrorCode());
    }

    @Test
    void refresh_success() {
        Claims claims = mock(Claims.class);
        Account account = createAccount(1L, true);
        AuthResponse expected = new AuthResponse("Bearer", "acc2", 900, "ref2", 604800);

        when(jwtService.parse("valid")).thenReturn(claims);
        when(claims.get("type", String.class)).thenReturn(TokenType.REFRESH.name());
        when(claims.getId()).thenReturn("jti-1");
        when(claims.get("sid", String.class)).thenReturn("sid-1");
        when(claims.getSubject()).thenReturn("fazil");
        when(blacklistRepository.findByJti("jti-1")).thenReturn(Optional.empty());
        when(accountRepository.findByUsername("fazil")).thenReturn(Optional.of(account));
        when(tokenService.issuePair(account, "sid-1")).thenReturn(expected);

        AuthResponse res = authService.refresh("valid");

        assertEquals(expected, res);
        verify(blacklistService).revokeSession("sid-1", RevokeReason.REFRESH_ROTATION);
    }

    // --- logout / logoutAll ---

    @Test
    void logout_revokesCurrentSession() {
        AuthPrincipal principal = createPrincipal(1L, "sid-1");

        authService.logout(principal);

        verify(blacklistService).revokeSession("sid-1", RevokeReason.LOGOUT);
    }

    @Test
    void logoutAll_revokesAllForAccount() {
        AuthPrincipal principal = createPrincipal(1L, "sid-1");

        authService.logoutAll(principal);

        verify(blacklistService).revokeAll(1L, RevokeReason.LOGOUT_ALL);
    }

    // --- me ---

    @Test
    void me_success() {
        AuthPrincipal principal = createPrincipal(1L, "sid-1");
        Account account = createAccount(1L, true);
        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));

        AccountResponse res = authService.me(principal);

        assertEquals(1L, res.id());
        assertEquals("fazil", res.username());
    }

    @Test
    void me_notFound_throws() {
        AuthPrincipal principal = createPrincipal(1L, "sid-1");
        when(accountRepository.findById(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class, () -> authService.me(principal));
        assertEquals(ErrorCode.ACCOUNT_NOT_FOUND, ex.getErrorCode());
    }

    // --- sessions ---

    @Test
    void sessions_returnsActiveWithCurrentFlag() {
        AuthPrincipal principal = createPrincipal(1L, "sid-1");
        AuthToken t1 = AuthToken.builder()
                .sessionId("sid-1").issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(100)).build();
        AuthToken t2 = AuthToken.builder()
                .sessionId("sid-2").issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(100)).build();

        when(authTokenRepository.findActive(eq(1L), eq(TokenType.REFRESH), any(Instant.class)))
                .thenReturn(List.of(t1, t2));

        List<SessionResponse> result = authService.sessions(principal);

        assertEquals(2, result.size());
        assertTrue(result.get(0).current());
        assertFalse(result.get(1).current());
    }

    // --- revokeSession ---

    @Test
    void revokeSession_success() {
        AuthPrincipal principal = createPrincipal(1L, "sid-1");
        AuthToken token = AuthToken.builder().account(createAccount(1L, true)).build();
        when(authTokenRepository.findAllBySessionIdAndRevokedFalse("sid-2")).thenReturn(List.of(token));

        authService.revokeSession(principal, "sid-2");

        verify(blacklistService).revokeSession("sid-2", RevokeReason.SESSION_REVOKED);
    }

    @Test
    void revokeSession_emptyTokens_throwsNotFound() {
        AuthPrincipal principal = createPrincipal(1L, "sid-1");
        when(authTokenRepository.findAllBySessionIdAndRevokedFalse("sid-2")).thenReturn(List.of());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> authService.revokeSession(principal, "sid-2"));
        assertEquals(ErrorCode.SESSION_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void revokeSession_belongsToOtherUser_throwsNotFound() {
        AuthPrincipal principal = createPrincipal(1L, "sid-1");
        AuthToken otherUserToken = AuthToken.builder().account(createAccount(99L, true)).build();
        when(authTokenRepository.findAllBySessionIdAndRevokedFalse("sid-2")).thenReturn(List.of(otherUserToken));

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> authService.revokeSession(principal, "sid-2"));
        assertEquals(ErrorCode.SESSION_NOT_FOUND, ex.getErrorCode());
    }

    // --- changePassword ---

    @Test
    void changePassword_accountNotFound_throws() {
        AuthPrincipal principal = createPrincipal(1L, "sid-1");
        ChangePasswordRequest req = new ChangePasswordRequest("old", "new");
        when(accountRepository.findById(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> authService.changePassword(principal, req));
        assertEquals(ErrorCode.ACCOUNT_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void changePassword_wrongOldPassword_throws() {
        AuthPrincipal principal = createPrincipal(1L, "sid-1");
        Account account = createAccount(1L, true);
        ChangePasswordRequest req = new ChangePasswordRequest("wrong", "new");
        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
        when(passwordEncoder.matches("wrong", "encoded-pass")).thenReturn(false);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> authService.changePassword(principal, req));
        assertEquals(ErrorCode.AUTH_OLD_PASSWORD_WRONG, ex.getErrorCode());
    }

    @Test
    void changePassword_samePassword_throws() {
        AuthPrincipal principal = createPrincipal(1L, "sid-1");
        Account account = createAccount(1L, true);
        ChangePasswordRequest req = new ChangePasswordRequest("old", "old");
        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
        when(passwordEncoder.matches("old", "encoded-pass")).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> authService.changePassword(principal, req));
        assertEquals(ErrorCode.AUTH_PASSWORD_SAME, ex.getErrorCode());
    }

    @Test
    void changePassword_success() {
        AuthPrincipal principal = createPrincipal(1L, "sid-1");
        Account account = createAccount(1L, true);
        ChangePasswordRequest req = new ChangePasswordRequest("old", "NewPass123");
        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
        when(passwordEncoder.matches("old", "encoded-pass")).thenReturn(true);
        when(passwordEncoder.matches("NewPass123", "encoded-pass")).thenReturn(false);
        when(passwordEncoder.encode("NewPass123")).thenReturn("new-encoded");

        authService.changePassword(principal, req);

        assertEquals("new-encoded", account.getPassword());
        assertNotNull(account.getPasswordChangedAt());
        verify(accountRepository).save(account);
        verify(blacklistService).revokeAll(1L, RevokeReason.PASSWORD_CHANGED);
    }
}