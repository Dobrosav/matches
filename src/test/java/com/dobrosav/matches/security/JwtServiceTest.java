package com.dobrosav.matches.security;

import com.auth0.jwt.exceptions.JWTDecodeException;
import com.auth0.jwt.exceptions.SignatureVerificationException;
import com.auth0.jwt.exceptions.TokenExpiredException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;
    private String email;

    // 32 bytes encoded in Base64
    private static final String SECRET_KEY = "NDI0MjQyNDI0MjQyNDI0MjQyNDI0MjQyNDI0MjQyNDI="; 
    private static final long ACCESS_EXPIRATION = 1000 * 60 * 60; // 1 hour
    private static final long REFRESH_EXPIRATION = 1000 * 60 * 60 * 24; // 24 hours

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secretKey", SECRET_KEY);
        ReflectionTestUtils.setField(jwtService, "accessTokenExpiration", ACCESS_EXPIRATION);
        ReflectionTestUtils.setField(jwtService, "refreshTokenExpiration", REFRESH_EXPIRATION);

        email = "testuser@example.com";
    }

    @Test
    void testGenerateToken() {
        String token = jwtService.generateToken(email);
        assertNotNull(token);
        assertFalse(token.isEmpty());
    }

    @Test
    void testExtractUsername() {
        String token = jwtService.generateToken(email);
        String username = jwtService.extractUsername(token);
        assertEquals(email, username);
    }

    @Test
    void testIsTokenValid() {
        String token = jwtService.generateToken(email);
        assertTrue(jwtService.isTokenValid(token, email));
    }

    @Test
    void testIsTokenValid_InvalidUser() {
        String token = jwtService.generateToken(email);
        String otherEmail = "otheruser@example.com";
        assertFalse(jwtService.isTokenValid(token, otherEmail));
    }

    @Test
    void testGenerateTokenWithExtraClaims() {
        Map<String, Object> claims = new HashMap<>();
        claims.put("role", "admin");
        String token = jwtService.generateToken(claims, email);

        assertEquals(email, jwtService.extractUsername(token));
        assertEquals("admin", jwtService.extractClaim(token, jwt -> jwt.getClaim("role").asString()));
    }
    
    @Test
    void testGenerateRefreshToken() {
        String token = jwtService.generateRefreshToken(email);
        assertNotNull(token);
        assertTrue(jwtService.isTokenValid(token, email));
    }

    @Test
    void testTokenExpiration() {
        ReflectionTestUtils.setField(jwtService, "accessTokenExpiration", -2000L);

        String token = jwtService.generateToken(email);

        assertThrows(TokenExpiredException.class, () -> jwtService.isTokenValid(token, email));
    }

    @Test
    void testInvalidSignatureThrowsException() {
        String token = jwtService.generateToken(email);
        String[] parts = token.split("\\.");
        String tamperedSignature = parts[2].endsWith("a")
                ? parts[2].substring(0, parts[2].length() - 1) + "b"
                : parts[2].substring(0, parts[2].length() - 1) + "a";
        String tamperedToken = parts[0] + "." + parts[1] + "." + tamperedSignature;

        assertThrows(SignatureVerificationException.class, () -> jwtService.extractUsername(tamperedToken));
        assertThrows(SignatureVerificationException.class, () -> jwtService.isTokenValid(tamperedToken, email));
    }

    @Test
    void testMalformedTokenThrowsException() {
        assertThrows(JWTDecodeException.class, () -> jwtService.extractUsername("not.a.valid.jwt"));
    }
}
