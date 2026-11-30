package com.example.videogamesshop.service;

import com.example.videogamesshop.entity.RevokedToken;
import com.example.videogamesshop.repository.RevokedTokenRepository;
import com.example.videogamesshop.security.JwtService;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RevokedTokenService {

    private final RevokedTokenRepository revokedTokenRepository;
    private final JwtService jwtService;

    @Transactional
    public void revoke(String token) {
        String jti = jwtService.extractTokenId(token);
        Instant expiresAt = jwtService.extractExpiration(token);
        if (jti != null && !revokedTokenRepository.existsById(jti)) {
            revokedTokenRepository.save(new RevokedToken(jti, expiresAt));
        }
    }

    @Transactional(readOnly = true)
    public boolean isRevoked(String token) {
        String jti = jwtService.extractTokenId(token);
        return jti != null && revokedTokenRepository.existsById(jti);
    }

    @Scheduled(fixedDelayString = "${app.jwt.revoked-cleanup-interval-ms:3600000}")
    @Transactional
    public void cleanupExpired() {
        revokedTokenRepository.deleteByExpiresAtBefore(Instant.now());
    }
}
