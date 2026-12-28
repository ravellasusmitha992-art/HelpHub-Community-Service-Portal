package com.helphub.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import javax.crypto.SecretKey;
import java.util.Date;

@Service
public class JwtService {
    private final SecretKey key;

    public JwtService(@Value("${helphub.jwt.secret:}") String secret) {
        key = Keys.hmacShaKeyFor(SigningKeys.keyBytes(secret));
        if (secret == null || secret.isBlank()) {
            System.getLogger(JwtService.class.getName()).log(System.Logger.Level.WARNING,
                    "Using an ephemeral JWT key; sessions will expire on restart. Configure HELPHUB_JWT_SECRET for stable deployments.");
        }
    }

    public String create(String email, String role) {
        long now = System.currentTimeMillis();
        return Jwts.builder().subject(email).claim("role", role)
                .issuedAt(new Date(now)).expiration(new Date(now + 86_400_000L)).signWith(key).compact();
    }

    public String email(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().getSubject();
    }
}
