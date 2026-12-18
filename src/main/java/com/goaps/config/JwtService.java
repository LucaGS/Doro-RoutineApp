package com.goaps.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import com.goaps.user.User;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import javax.crypto.SecretKey;
import java.security.Key;

@Service
public class JwtService {
    @Value("${jwt.secret-key}")
    private String secretKey;

    /**
     * Gültigkeit eines Tokens. Die App holt sich beim Start einen frischen
     * Token (/auth/refresh), wer sie regelmäßig öffnet, bleibt also angemeldet.
     * Abmelden entwertet alle Tokens sofort über die Token-Version.
     */
    @Value("${jwt.expiration-days:365}")
    private long expirationDays = 365;

    public <T> T extractClaim(String token, Function<Claims, T> claimsresolver){
        final Claims claims = extractAllClaims(token);
        return claimsresolver.apply(claims);
    }
    public String extractUsername(String token) {
        return extractClaim(token,Claims::getSubject);
    }
    
    private Claims extractAllClaims(String token) {
        JwtParser parser = Jwts
                .parser()
                .verifyWith(getSignInKey())
                .build();

        return parser
                .parseSignedClaims(token)
                .getPayload();
    }
    static final String TOKEN_VERSION_CLAIM = "tv";

    public String generateToken(UserDetails userDetails){
        Map<String, Object> claims = new HashMap<>();
        if (userDetails instanceof User user) {
            claims.put(TOKEN_VERSION_CLAIM, user.currentTokenVersion());
        }
        return generateToken(claims, userDetails);
    }
    private SecretKey signingKey;

    /**
     * Prüft das Secret beim Start: Es muss Base64 sein und mindestens 256 Bit (32 Byte) haben.
     * Ein ungültiges Secret verhindert den Start, statt still einen schwachen Schlüssel zu nutzen.
     */
    @PostConstruct
    void initSigningKey() {
        if (secretKey == null || secretKey.isBlank()) {
            throw new IllegalStateException("JWT_SECRET_KEY ist nicht gesetzt");
        }
        byte[] keyBytes;
        try {
            keyBytes = Decoders.BASE64.decode(secretKey.trim());
        } catch (RuntimeException e) {
            throw new IllegalStateException("JWT_SECRET_KEY muss Base64-kodiert sein (z. B. openssl rand -base64 64)");
        }
        if (keyBytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET_KEY ist zu kurz: mindestens 32 Byte (256 Bit) nötig");
        }
        signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    private SecretKey getSignInKey() {
        return signingKey;
    }

    public String generateToken(
            Map<String, Object> extraClaims,
            UserDetails userDetails
    ){
        return Jwts
                .builder()
                .claims(extraClaims)
                .subject(userDetails.getUsername())
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + expirationDays * 24L * 60 * 60 * 1000))
                .signWith(getSignInKey(), Jwts.SIG.HS256)
                .compact();

    }
    public boolean isTokenValid(String token, UserDetails userDetails){
        final Claims claims = extractAllClaims(token);
        if (!userDetails.getUsername().equals(claims.getSubject())
                || claims.getExpiration() == null
                || claims.getExpiration().before(new Date())) {
            return false;
        }
        if (userDetails instanceof User user) {
            Integer version = claims.get(TOKEN_VERSION_CLAIM, Integer.class);
            return version != null && version == user.currentTokenVersion();
        }
        return true;
    }

    private boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    private Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }
}
