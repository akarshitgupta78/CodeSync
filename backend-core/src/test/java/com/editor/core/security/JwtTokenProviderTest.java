package com.editor.core.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.Base64;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenProviderTest {

    private static final String BASE64_SECRET =
            Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes());

    @Test
    void generateAndValidateToken_withBase64Secret_succeeds() {
        JwtTokenProvider provider = new JwtTokenProvider(BASE64_SECRET, 86_400_000L);
        Authentication auth = new UsernamePasswordAuthenticationToken("alice", "password", Collections.emptyList());

        String token = provider.generateToken(auth, "user-123");

        assertTrue(provider.validateToken(token));
        assertEquals("alice", provider.getUsernameFromJwt(token));
        assertEquals("user-123", provider.getUserIdFromJwt(token));
    }

    @Test
    void generateAndValidateToken_withNonBase64Secret_fallsBackToSha256() {
        JwtTokenProvider provider = new JwtTokenProvider("plain-render-generated-secret-value", 86_400_000L);
        Authentication auth = new UsernamePasswordAuthenticationToken("bob", "password", Collections.emptyList());

        String token = provider.generateToken(auth, "user-456");

        assertTrue(provider.validateToken(token));
        assertEquals("bob", provider.getUsernameFromJwt(token));
        assertEquals("user-456", provider.getUserIdFromJwt(token));
    }

    @Test
    void validateToken_rejectsExpiredAndTamperedTokens() {
        JwtTokenProvider expiredProvider = new JwtTokenProvider(BASE64_SECRET, -1_000L);
        Authentication auth = new UsernamePasswordAuthenticationToken("alice", "password", Collections.emptyList());
        String expiredToken = expiredProvider.generateToken(auth, "user-123");

        assertFalse(expiredProvider.validateToken(expiredToken));
        assertFalse(expiredProvider.validateToken(expiredToken + "tampered"));
        assertFalse(expiredProvider.validateToken("not-a-jwt"));
    }
}
