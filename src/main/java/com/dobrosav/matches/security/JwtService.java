package com.dobrosav.matches.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Base64;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

@Service
public class JwtService {

    @Value("${application.security.jwt.secret-key}")
    private String secretKey;
    @Value("${application.security.jwt.access-token.expiration}")
    private long accessTokenExpiration;
    @Value("${application.security.jwt.refresh-token.expiration}")
    public long refreshTokenExpiration;

    public String extractUsername(String token) {
        return extractClaim(token, DecodedJWT::getSubject);
    }

    public <T> T extractClaim(String token, Function<DecodedJWT, T> claimsResolver) {
        final DecodedJWT decodedJwt = verifyToken(token);
        return claimsResolver.apply(decodedJwt);
    }

    public String generateToken(String email) {
        return generateToken(new HashMap<>(), email);
    }

    public String generateToken(Map<String, Object> extraClaims, String email) {
        return buildToken(extraClaims, email, accessTokenExpiration);
    }

    public String generateRefreshToken(String email) {
        return buildToken(new HashMap<>(), email, refreshTokenExpiration);
    }

    private String buildToken(Map<String, Object> extraClaims, String email, long expiration) {
        long now = System.currentTimeMillis();
        var builder = JWT.create();
        if (extraClaims != null && !extraClaims.isEmpty()) {
            builder.withPayload(extraClaims);
        }
        return builder
                .withSubject(email)
                .withIssuedAt(new Date(now))
                .withExpiresAt(new Date(now + expiration))
                .sign(getSigningAlgorithm());
    }

    public boolean isTokenValid(String token, String email) {
        final String username = extractUsername(token);
        return (username != null && username.equals(email)) && !isTokenExpired(token);
    }

    private boolean isTokenExpired(String token) {
        Date expiration = extractExpiration(token);
        return expiration == null || expiration.before(new Date());
    }

    private Date extractExpiration(String token) {
        return extractClaim(token, DecodedJWT::getExpiresAt);
    }

    private DecodedJWT verifyToken(String token) {
        return JWT.require(getSigningAlgorithm())
                .build()
                .verify(token);
    }

    private Algorithm getSigningAlgorithm() {
        byte[] keyBytes = Base64.getDecoder().decode(secretKey);
        return Algorithm.HMAC256(keyBytes);
    }
}
