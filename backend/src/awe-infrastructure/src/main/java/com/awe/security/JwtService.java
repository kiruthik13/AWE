package com.awe.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;

@Service
public class JwtService {
    private final SecretKey key;
    private final String issuer;
    private final String audience;
    private final long expirationHours;

    public JwtService(
        @Value("${awe.jwt.secret}") String secret,
        @Value("${awe.jwt.issuer}") String issuer,
        @Value("${awe.jwt.audience}") String audience,
        @Value("${awe.jwt.expiration-hours:12}") long expirationHours
    ) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.issuer = issuer;
        this.audience = audience;
        this.expirationHours = expirationHours;
    }

    public String generateToken(Long tenantId, String tenantCode, Long userId, String subjectRef,
                                String displayName, String email, List<String> roles) {
        Instant now = Instant.now();
        return Jwts.builder()
            .issuer(issuer)
            .audience().add(audience).and()
            .subject(subjectRef)
            .claim("tenant_id", tenantId)
            .claim("tenant_code", tenantCode)
            .claim("user_id", userId)
            .claim("name", displayName)
            .claim("email", email)
            .claim("roles", roles)
            .issuedAt(Date.from(now))
            .expiration(Date.from(now.plus(expirationHours, ChronoUnit.HOURS)))
            .signWith(key)
            .compact();
    }

    public Claims parseToken(String token) {
        return Jwts.parser()
            .verifyWith(key)
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }
}
