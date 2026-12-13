package ru.otus.teremapp.service;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;
import ru.otus.teremapp.config.SecurityConfigProperties;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
public class JwtService {

    private final SecurityConfigProperties properties;
    private final SecretKey secretKey;

    public JwtService(SecurityConfigProperties properties) {
        this.properties = properties;
        this.secretKey = Keys.hmacShaKeyFor(properties.getSecretKey().getBytes(StandardCharsets.UTF_8));;
    }

    public String createToken(Long id) {
        long currentTimeMillis = System.currentTimeMillis();
        return Jwts.builder()
                .subject(id.toString())
                .issuedAt(new Date(currentTimeMillis))
                .expiration(new Date(currentTimeMillis + properties.getTtl()))
                .signWith(secretKey)
                .compact();
    }

    public Long getId(String token) {
        String sub = Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
        return Long.parseLong(sub);
    }
}
