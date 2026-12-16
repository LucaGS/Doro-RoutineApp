package com.goaps.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import com.goaps.user.User;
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
    private SecretKey getSignInKey() {
        try {
            byte[] keyBytes = Decoders.BASE64.decode(secretKey);
            return Keys.hmacShaKeyFor(keyBytes);
        } catch (Exception e) {
            // If the key is not valid Base64, use it directly
            return Keys.hmacShaKeyFor(secretKey.getBytes());
        }
    }
    public String generateToken(
            Map<String, Object> extraClaims,
            UserDetails userDetails
    ){
        return Jwts
                .builder()
                .setClaims(extraClaims)
                .setSubject(userDetails.getUsername())
                .setIssuedAt(new Date(System.currentTimeMillis()))
                .setExpiration(new Date(System.currentTimeMillis() + 1000 * 60 * 60 * 24)) // 24 hours
                .signWith(getSignInKey(), SignatureAlgorithm.HS256)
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
