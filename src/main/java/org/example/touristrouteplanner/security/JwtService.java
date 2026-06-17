package org.example.touristrouteplanner.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.MacAlgorithm;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.security.Key;
import java.util.Date;

@Component
public class JwtService {

    @Value("${spring.jwt.secret}")
    private String secretBase64;

    @Value("${spring.jwt.accessTokenExpiration:15}")
    private long accessExpMinutes;

    private static final MacAlgorithm ALG = Jwts.SIG.HS256;

    private Key key() {
        byte[] keyBytes = Decoders.BASE64.decode(secretBase64);

        return Keys.hmacShaKeyFor(keyBytes);
    }

    public String generate(String subjectUsername) {
        long now = System.currentTimeMillis();

        return Jwts.builder()
                .subject(subjectUsername)
                .issuedAt(new Date(now))
                .expiration(new Date(now + accessExpMinutes * 60_000))
                .signWith(key())
                .compact();
    }

    public String extractSubject(String username) {
        Claims c = extractAllClaims(username);
        return c.getSubject();
    }

    public boolean isValid(String token, String expectedSubject) {
        Claims c = extractAllClaims(token);

        return expectedSubject.equalsIgnoreCase(c.getSubject())
                && c.getExpiration().after(new Date());
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith((SecretKey) key())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
