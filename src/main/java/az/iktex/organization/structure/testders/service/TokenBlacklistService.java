package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.AuthToken;
import az.iktex.organization.structure.testders.entity.TokenBlacklist;
import az.iktex.organization.structure.testders.enums.RevokeReason;
import az.iktex.organization.structure.testders.repository.AuthTokenRepository;
import az.iktex.organization.structure.testders.repository.TokenBlacklistRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TokenBlacklistService {

    private final TokenBlacklistRepository blacklistRepository;
    private final AuthTokenRepository authTokenRepository;

    public boolean isBlacklisted(String jti) {
        return blacklistRepository.existsByJti(jti);
    }

    @Transactional
    public void blacklist(AuthToken token, RevokeReason reason) {
        Instant now = Instant.now();

        if (!token.isRevoked()) {
            token.setRevoked(true);
            token.setRevokedAt(now);
            token.setRevokeReason(reason);
            authTokenRepository.save(token);
        }

        if (token.getExpiresAt().isBefore(now)) {
            return;
        }

        if (blacklistRepository.existsByJti(token.getJti())) {
            return;
        }

        try {
            TokenBlacklist entry = TokenBlacklist.builder()
                    .jti(token.getJti())
                    .accountId(token.getAccount().getId())
                    .tokenType(token.getTokenType())
                    .reason(reason)
                    .expiresAt(token.getExpiresAt())
                    .build();
            blacklistRepository.save(entry);
        } catch (DataIntegrityViolationException ex) {
            log.debug("Token jti={} already blacklisted concurrently", token.getJti());
        }
    }

    @Transactional
    public void revokeSession(String sessionId, RevokeReason reason) {
        List<AuthToken> tokens = authTokenRepository.findAllBySessionIdAndRevokedFalse(sessionId);
        tokens.forEach(t -> blacklist(t, reason));
    }

    @Transactional
    public void revokeAll(Long accountId, RevokeReason reason) {
        List<AuthToken> tokens = authTokenRepository.findAllByAccountIdAndRevokedFalse(accountId);
        tokens.forEach(t -> blacklist(t, reason));
    }
}