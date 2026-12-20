package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Account;
import az.iktex.organization.structure.testders.entity.AuthToken;
import az.iktex.organization.structure.testders.entity.TokenBlacklist;
import az.iktex.organization.structure.testders.enums.RevokeReason;
import az.iktex.organization.structure.testders.enums.TokenType;
import az.iktex.organization.structure.testders.repository.AuthTokenRepository;
import az.iktex.organization.structure.testders.repository.TokenBlacklistRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TokenBlacklistServiceTest {

    @Mock
    private TokenBlacklistRepository blacklistRepository;

    @Mock
    private AuthTokenRepository authTokenRepository;

    @InjectMocks
    private TokenBlacklistService tokenBlacklistService;

    private AuthToken createToken(String jti, boolean revoked, Instant expiresAt) {
        Account account = new Account();
        account.setId(1L);

        return AuthToken.builder()
                .id(10L)
                .jti(jti)
                .sessionId("session-123")
                .tokenType(TokenType.ACCESS)
                .account(account)
                .issuedAt(Instant.now().minusSeconds(60))
                .expiresAt(expiresAt)
                .revoked(revoked)
                .build();
    }

    @Test
    void isBlacklisted_returnsTrueWhenExists() {
        when(blacklistRepository.existsByJti("jti-1")).thenReturn(true);

        assertTrue(tokenBlacklistService.isBlacklisted("jti-1"));
        verify(blacklistRepository).existsByJti("jti-1");
    }

    @Test
    void isBlacklisted_returnsFalseWhenNotExists() {
        when(blacklistRepository.existsByJti("jti-2")).thenReturn(false);

        assertFalse(tokenBlacklistService.isBlacklisted("jti-2"));
        verify(blacklistRepository).existsByJti("jti-2");
    }

    @Test
    void blacklist_activeToken_revokesAndSavesToBlacklist() {
        AuthToken token = createToken("jti-active", false, Instant.now().plusSeconds(600));
        when(blacklistRepository.existsByJti("jti-active")).thenReturn(false);

        tokenBlacklistService.blacklist(token, RevokeReason.LOGOUT);

        assertTrue(token.isRevoked());
        assertNotNull(token.getRevokedAt());
        assertEquals(RevokeReason.LOGOUT, token.getRevokeReason());
        verify(authTokenRepository).save(token);

        ArgumentCaptor<TokenBlacklist> captor = ArgumentCaptor.forClass(TokenBlacklist.class);
        verify(blacklistRepository).save(captor.capture());

        TokenBlacklist saved = captor.getValue();
        assertEquals("jti-active", saved.getJti());
        assertEquals(1L, saved.getAccountId());
        assertEquals(TokenType.ACCESS, saved.getTokenType());
        assertEquals(RevokeReason.LOGOUT, saved.getReason());
        assertEquals(token.getExpiresAt(), saved.getExpiresAt());
    }

    @Test
    void blacklist_alreadyRevokedToken_skipsAuthTokenSaveButAddsToBlacklist() {
        AuthToken token = createToken("jti-revoked", true, Instant.now().plusSeconds(600));
        when(blacklistRepository.existsByJti("jti-revoked")).thenReturn(false);

        tokenBlacklistService.blacklist(token, RevokeReason.ADMIN_REVOKE);

        verify(authTokenRepository, never()).save(any());
        verify(blacklistRepository).save(any(TokenBlacklist.class));
    }

    @Test
    void blacklist_expiredToken_marksRevokedAndDoesNotSaveToBlacklist() {
        AuthToken token = createToken("jti-expired", false, Instant.now().minusSeconds(60));

        tokenBlacklistService.blacklist(token, RevokeReason.LOGOUT);

        assertTrue(token.isRevoked());
        verify(authTokenRepository).save(token);
        verify(blacklistRepository, never()).existsByJti(any());
        verify(blacklistRepository, never()).save(any());
    }

    @Test
    void blacklist_alreadyInBlacklist_doesNotSaveDuplicate() {
        AuthToken token = createToken("jti-dup", false, Instant.now().plusSeconds(600));
        when(blacklistRepository.existsByJti("jti-dup")).thenReturn(true);

        tokenBlacklistService.blacklist(token, RevokeReason.LOGOUT);

        verify(authTokenRepository).save(token);
        verify(blacklistRepository, never()).save(any());
    }

    @Test
    void blacklist_concurrentInsert_swallowsDataIntegrityViolationException() {
        AuthToken token = createToken("jti-race", false, Instant.now().plusSeconds(600));
        when(blacklistRepository.existsByJti("jti-race")).thenReturn(false);
        when(blacklistRepository.save(any(TokenBlacklist.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate key"));

        assertDoesNotThrow(() -> tokenBlacklistService.blacklist(token, RevokeReason.LOGOUT));

        verify(authTokenRepository).save(token);
        verify(blacklistRepository).save(any(TokenBlacklist.class));
    }

    @Test
    void revokeSession_blacklistsAllActiveTokensInSession() {
        AuthToken t1 = createToken("jti-s1", false, Instant.now().plusSeconds(600));
        AuthToken t2 = createToken("jti-s2", false, Instant.now().plusSeconds(600));
        when(authTokenRepository.findAllBySessionIdAndRevokedFalse("session-123"))
                .thenReturn(List.of(t1, t2));
        when(blacklistRepository.existsByJti(any())).thenReturn(false);

        tokenBlacklistService.revokeSession("session-123", RevokeReason.SESSION_REVOKED);

        verify(authTokenRepository).findAllBySessionIdAndRevokedFalse("session-123");
        verify(authTokenRepository, times(2)).save(any(AuthToken.class));
        verify(blacklistRepository, times(2)).save(any(TokenBlacklist.class));
    }

    @Test
    void revokeAll_blacklistsAllActiveTokensForAccount() {
        AuthToken t1 = createToken("jti-a1", false, Instant.now().plusSeconds(600));
        AuthToken t2 = createToken("jti-a2", false, Instant.now().plusSeconds(600));
        when(authTokenRepository.findAllByAccountIdAndRevokedFalse(1L))
                .thenReturn(List.of(t1, t2));
        when(blacklistRepository.existsByJti(any())).thenReturn(false);

        tokenBlacklistService.revokeAll(1L, RevokeReason.PASSWORD_CHANGED);

        verify(authTokenRepository).findAllByAccountIdAndRevokedFalse(1L);
        verify(authTokenRepository, times(2)).save(any(AuthToken.class));
        verify(blacklistRepository, times(2)).save(any(TokenBlacklist.class));
    }
}