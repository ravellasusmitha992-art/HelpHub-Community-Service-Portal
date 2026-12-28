package com.helphub.security;
import io.jsonwebtoken.Jwts;import io.jsonwebtoken.security.Keys;import org.springframework.stereotype.Service;import javax.crypto.SecretKey;import java.nio.charset.StandardCharsets;import java.util.Date;
@Service public class JwtService{
 private final SecretKey key=Keys.hmacShaKeyFor("HelpHub-Development-Secret-Key-Change-Before-Deploy-2026".getBytes(StandardCharsets.UTF_8));
 public String create(String email,String role){long n=System.currentTimeMillis();return Jwts.builder().subject(email).claim("role",role).issuedAt(new Date(n)).expiration(new Date(n+86400000)).signWith(key).compact();}
 public String email(String token){return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().getSubject();}
}
