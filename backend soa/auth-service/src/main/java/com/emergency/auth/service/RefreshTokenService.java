package com.emergency.auth.service;

import com.emergency.auth.exception.TokenRefreshException;
import com.emergency.auth.model.RefreshToken;
import com.emergency.auth.model.User;
import com.emergency.auth.repository.RefreshTokenRepository;
import com.emergency.auth.security.JwtUtil;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtUtil jwtUtil;

    public RefreshTokenService(RefreshTokenRepository refreshTokenRepository, JwtUtil jwtUtil) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtUtil = jwtUtil;
    }

    public RefreshToken createRefreshToken(User user) {
        return createRefreshToken(user, jwtUtil.getRefreshTokenExpirationMs());
    }

    public RefreshToken createRefreshToken(User user, long customExpirationMs) {
        RefreshToken refreshToken = new RefreshToken(
                UUID.randomUUID().toString(),
                user,
                Instant.now().plusMillis(customExpirationMs)
        );
        return refreshTokenRepository.save(refreshToken);
    }

    @Transactional(readOnly = true)
    public Optional<RefreshToken> findByToken(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        return refreshTokenRepository.findByToken(token);
    }

    public RefreshToken verifyExpirationAndStatus(RefreshToken token) {
        if (token == null) {
            throw new TokenRefreshException("Invalid refresh token");
        }

        if (token.isRevoked()) {
            throw new TokenRefreshException("Refresh token is revoked");
        }

        if (token.isExpired()) {
            throw new TokenRefreshException("Refresh token has expired");
        }

        if (token.getUser() == null || !token.getUser().isActive()) {
            throw new TokenRefreshException("User account is inactive or not found");
        }

        return token;
    }

    public void revokeToken(RefreshToken token) {
        if (token != null && !token.isRevoked()) {
            token.setRevoked(true);
            refreshTokenRepository.save(token);
        }
    }

    public void revokeAllUserTokens(User user) {
        if (user != null) {
            refreshTokenRepository.revokeAllByUser(user);
        }
    }

    public void deleteByUser(User user) {
        if (user != null) {
            refreshTokenRepository.deleteByUser(user);
        }
    }

    @Scheduled(fixedRate = 86400000) // Daily cleanup
    public int purgeExpiredOrRevokedTokens() {
        return refreshTokenRepository.deleteExpiredOrRevoked(Instant.now());
    }
}
