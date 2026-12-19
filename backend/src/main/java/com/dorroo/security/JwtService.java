package com.dorroo.security;

import com.dorroo.user.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import javax.crypto.SecretKey;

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

    static final String SCOPE_CLAIM = "scope";
    public static final String ADMIN_SCOPE = "admin";
    public static final String ADMIN_SUBJECT_PREFIX = "admin:";

    /**
     * Token für das Admin-Dashboard. Er gehört zu einem App-Konto mit Rolle ADMIN, trägt
     * aber den Scope "admin" und gilt nur für /api/v1/admin/**. Die Token-Version des
     * Kontos steckt mit drin: Abmelden auf allen Geräten entwertet auch Admin-Sitzungen.
     */
    public String generateAdminToken(User user, java.time.Duration validity) {
        return Jwts.builder()
                .claims(Map.of(SCOPE_CLAIM, ADMIN_SCOPE, TOKEN_VERSION_CLAIM, user.currentTokenVersion()))
                .subject(ADMIN_SUBJECT_PREFIX + user.getEmail())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + validity.toMillis()))
                .signWith(getSignInKey(), Jwts.SIG.HS256)
                .compact();
    }

    /** Liefert die Claims eines gültigen Admin-Tokens, sonst null. */
    public Claims parseAdminToken(String token) {
        try {
            Claims claims = extractAllClaims(token);
            if (!ADMIN_SCOPE.equals(claims.get(SCOPE_CLAIM, String.class))
                    || claims.getSubject() == null || !claims.getSubject().startsWith(ADMIN_SUBJECT_PREFIX)
                    || claims.getExpiration() == null || claims.getExpiration().before(new Date())) {
                return null;
            }
            return claims;
        } catch (RuntimeException e) {
            return null;
        }
    }

    public static String adminEmail(Claims claims) {
        return claims.getSubject().substring(ADMIN_SUBJECT_PREFIX.length());
    }

    public static Integer tokenVersion(Claims claims) {
        return claims.get(TOKEN_VERSION_CLAIM, Integer.class);
    }

    private boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    private Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }
}
