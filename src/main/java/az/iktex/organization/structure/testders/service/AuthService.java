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
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AccountRepository accountRepository;
    private final AuthTokenRepository authTokenRepository;
    private final TokenBlacklistRepository blacklistRepository;
    private final TokenService tokenService;
    private final TokenBlacklistService blacklistService;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public AccountResponse register(RegisterRequest req) {
        if (accountRepository.existsByUsername(req.username())) {
            throw new AlreadyExistsException(ErrorCode.ACCOUNT_USERNAME_EXISTS);
        }
        if (accountRepository.existsByEmail(req.email())) {
            throw new AlreadyExistsException(ErrorCode.ACCOUNT_EMAIL_EXISTS);
        }

        Account account = Account.builder()
                .username(req.username())
                .email(req.email())
                .password(passwordEncoder.encode(req.password()))
                .role(Role.USER) // всегда USER при регистрации
                .enabled(true)
                .build();

        return AccountResponse.from(accountRepository.save(account));
    }

    @Transactional
    public AuthResponse login(LoginRequest req) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.login(), req.password())
        );

        Account account = accountRepository.findByUsernameOrEmail(req.login(), req.login())
                .orElseThrow(() -> new UnauthorizedException(ErrorCode.AUTH_BAD_CREDENTIALS));

        String sessionId = UUID.randomUUID().toString();
        return tokenService.issuePair(account, sessionId);
    }

    // Используем noRollbackFor, чтобы при reuse detection отзыв всех токенов (revokeAll)
    // зафиксировался в БД, несмотря на выбрасываемое UnauthorizedException (ERR-2706).
    @Transactional(noRollbackFor = UnauthorizedException.class)
    public AuthResponse refresh(String refreshToken) {
        Claims claims;
        try {
            claims = jwtService.parse(refreshToken);
        } catch (ExpiredJwtException e) {
            throw new UnauthorizedException(ErrorCode.AUTH_TOKEN_EXPIRED);
        } catch (JwtException | IllegalArgumentException e) {
            throw new UnauthorizedException(ErrorCode.AUTH_TOKEN_INVALID);
        }

        String type = claims.get("type", String.class);
        if (!TokenType.REFRESH.name().equals(type)) {
            throw new UnauthorizedException(ErrorCode.AUTH_TOKEN_TYPE_MISMATCH);
        }

        String jti = claims.getId();
        String sid = claims.get("sid", String.class);

        Optional<TokenBlacklist> blacklisted = blacklistRepository.findByJti(jti);
        if (blacklisted.isPresent()) {
            TokenBlacklist entry = blacklisted.get();
            if (entry.getReason() == RevokeReason.REFRESH_ROTATION) {
                blacklistService.revokeAll(entry.getAccountId(), RevokeReason.REFRESH_REUSE_DETECTED);
                throw new UnauthorizedException(ErrorCode.AUTH_REFRESH_REUSED);
            }
            throw new UnauthorizedException(ErrorCode.AUTH_TOKEN_REVOKED);
        }

        Account account = accountRepository.findByUsername(claims.getSubject())
                .orElseThrow(() -> new ForbiddenException(ErrorCode.AUTH_ACCOUNT_DISABLED));

        if (!account.isEnabled()) {
            throw new ForbiddenException(ErrorCode.AUTH_ACCOUNT_DISABLED);
        }

        blacklistService.revokeSession(sid, RevokeReason.REFRESH_ROTATION);
        return tokenService.issuePair(account, sid);
    }

    @Transactional
    public void logout(AuthPrincipal principal) {
        blacklistService.revokeSession(principal.sessionId(), RevokeReason.LOGOUT);
    }

    @Transactional
    public void logoutAll(AuthPrincipal principal) {
        blacklistService.revokeAll(principal.accountId(), RevokeReason.LOGOUT_ALL);
    }

    @Transactional(readOnly = true)
    public AccountResponse me(AuthPrincipal principal) {
        Account account = accountRepository.findById(principal.accountId())
                .orElseThrow(() -> new NotFoundException(ErrorCode.ACCOUNT_NOT_FOUND));
        return AccountResponse.from(account);
    }

    @Transactional(readOnly = true)
    public List<SessionResponse> sessions(AuthPrincipal principal) {
        List<AuthToken> active = authTokenRepository.findActive(
                principal.accountId(), TokenType.REFRESH, Instant.now());

        return active.stream()
                .map(t -> new SessionResponse(
                        t.getSessionId(),
                        t.getIssuedAt(),
                        t.getExpiresAt(),
                        t.getSessionId().equals(principal.sessionId())
                ))
                .toList();
    }

    @Transactional
    public void revokeSession(AuthPrincipal principal, String sessionId) {
        List<AuthToken> tokens = authTokenRepository.findAllBySessionIdAndRevokedFalse(sessionId);
        boolean belongsToUser = tokens.stream()
                .anyMatch(t -> t.getAccount().getId().equals(principal.accountId()));

        if (tokens.isEmpty() || !belongsToUser) {
            throw new NotFoundException(ErrorCode.SESSION_NOT_FOUND);
        }

        blacklistService.revokeSession(sessionId, RevokeReason.SESSION_REVOKED);
    }

    @Transactional
    public void changePassword(AuthPrincipal principal, ChangePasswordRequest req) {
        Account account = accountRepository.findById(principal.accountId())
                .orElseThrow(() -> new NotFoundException(ErrorCode.ACCOUNT_NOT_FOUND));

        if (!passwordEncoder.matches(req.oldPassword(), account.getPassword())) {
            throw new BusinessException(ErrorCode.AUTH_OLD_PASSWORD_WRONG);
        }

        if (passwordEncoder.matches(req.newPassword(), account.getPassword())) {
            throw new BusinessException(ErrorCode.AUTH_PASSWORD_SAME);
        }

        account.setPassword(passwordEncoder.encode(req.newPassword()));
        account.setPasswordChangedAt(Instant.now());
        accountRepository.save(account);

        blacklistService.revokeAll(account.getId(), RevokeReason.PASSWORD_CHANGED);
    }
}