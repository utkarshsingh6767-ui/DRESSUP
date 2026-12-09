package com.dressup.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.Date;
import javax.crypto.SecretKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);

    private final String configuredSecret;
    private final long expirationMs;
    private final Environment environment;

    private SecretKey signingKey;

    public JwtService(
            @Value("${dressup.jwt.secret:}") String configuredSecret,
            @Value("${dressup.jwt.expiration-ms:86400000}") long expirationMs,
            Environment environment) {
        this.configuredSecret = configuredSecret;
        this.expirationMs = expirationMs;
        this.environment = environment;
    }

    @PostConstruct
    public void initKey() {
        boolean isProd = Arrays.asList(environment.getActiveProfiles()).contains("prod");
        String trimmed = configuredSecret == null ? "" : configuredSecret.trim();

        if (trimmed.isEmpty() || trimmed.startsWith("CHANGE_ME")) {
            if (isProd) {
                throw new IllegalStateException("JWT_SECRET environment variable must be configured in production.");
            }
            byte[] randomBytes = new byte[48];
            new SecureRandom().nextBytes(randomBytes);
            this.signingKey = Keys.hmacShaKeyFor(randomBytes);
            log.warn("JWT_SECRET is not set. Generated an ephemeral runtime signing key for local development. Set JWT_SECRET in .env to persist sessions across restarts.");
            return;
        }

        byte[] keyBytes;
        try {
            byte[] decoded = Base64.getDecoder().decode(trimmed);
            keyBytes = decoded.length >= 32 ? decoded : trimmed.getBytes(StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            keyBytes = trimmed.getBytes(StandardCharsets.UTF_8);
        }

        if (keyBytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET must be at least 32 bytes (256 bits) long.");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateToken(UserPrincipal principal) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expirationMs);
        return Jwts.builder()
                .subject(String.valueOf(principal.getId()))
                .claim("email", principal.getEmail())
                .claim("name", principal.getName())
                .issuedAt(now)
                .expiration(expiry)
                .signWith(signingKey)
                .compact();
    }

    public Long extractUserId(String token) {
        Claims claims = parseClaims(token);
        return Long.parseLong(claims.getSubject());
    }

    public boolean isTokenValid(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
