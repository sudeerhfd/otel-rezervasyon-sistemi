package com.klu.otel.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtTokenProvider {

    private final SecretKey gizliAnahtar;
    private final long gecerlilikMs;

    public JwtTokenProvider(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-ms:86400000}") long gecerlilikMs) {
        this.gizliAnahtar = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.gecerlilikMs = gecerlilikMs;
    }

    public String tokenUret(KullaniciPrincipal principal) {
        Date simdi = new Date();
        Date bitis = new Date(simdi.getTime() + gecerlilikMs);

        return Jwts.builder()
                .subject(principal.getUsername())
                .claim("userId", principal.getId())
                .claim("rol", principal.getRol().name())
                .claim("kod", principal.getKullaniciKodu())
                .issuedAt(simdi)
                .expiration(bitis)
                .signWith(gizliAnahtar)
                .compact();
    }

    public String kullaniciAdiGetir(String token) {
        return claimsCoz(token).getSubject();
    }

    public boolean tokenGecerliMi(String token) {
        try {
            claimsCoz(token);
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    private Claims claimsCoz(String token) {
        return Jwts.parser()
                .verifyWith(gizliAnahtar)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
