package com.example.videogamesshop.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private final JwtService jwtService = new JwtService(
            "test-jwt-secret-key-with-at-least-32-bytes-length!",
            3600
    );

    @Test
    void shouldGenerateAndParseTokenClaims() {
        JwtPrincipal source = new JwtPrincipal(42L, "player_one", "USER");

        String token = jwtService.generateToken(source);
        JwtPrincipal parsed = jwtService.parseToken(token);

        assertEquals(42L, parsed.userId());
        assertEquals("player_one", parsed.username());
        assertEquals("USER", parsed.role());
        assertNotNull(jwtService.extractTokenId(token));
        assertTrue(jwtService.extractExpiration(token).isAfter(Instant.now()));
    }
}
