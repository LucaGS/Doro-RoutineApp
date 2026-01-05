package com.goaps.config;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collection;
import java.util.Collections;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        final String authHeader = request.getHeader("Authorization");
        final String method = request.getMethod();
        final String path = request.getRequestURI();

        Authentication beforeAuth = SecurityContextHolder.getContext().getAuthentication();
        log.debug(
                "JWT filter BEFORE method={} path={} authHeaderPresent={} authHeaderLength={} authenticationPresent={}",
                method,
                path,
                authHeader != null,
                authHeader != null ? authHeader.length() : 0,
                beforeAuth != null
        );

        // No token? Just continue. (Public endpoints will work, protected will be denied later.)
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            log.debug("JWT filter SKIP method={} path={} reason=missing-or-not-bearer", method, path);
            filterChain.doFilter(request, response);
            return;
        }

        final String jwt = authHeader.substring(7).trim();
        if (jwt.isBlank()) {
            writeAuthError(response, HttpServletResponse.SC_UNAUTHORIZED, "Bearer token is empty");
            return;
        }

        try {
            // If already authenticated, skip
            if (SecurityContextHolder.getContext().getAuthentication() != null) {
                log.debug("JWT filter SKIP method={} path={} reason=authentication-already-present principal={}",
                        method,
                        path,
                        SecurityContextHolder.getContext().getAuthentication().getName());
                filterChain.doFilter(request, response);
                return;
            }

            final String userEmail = jwtService.extractUsername(jwt);
            if (userEmail == null || userEmail.isBlank()) {
                log.debug("JWT filter method={} path={} reason=subject-missing tokenLength={}",
                        method, path, jwt.length());
                writeAuthError(response, HttpServletResponse.SC_UNAUTHORIZED, "JWT subject missing");
                return;
            }

            UserDetails userDetails;
            try {
                userDetails = userDetailsService.loadUserByUsername(userEmail);
            } catch (UsernameNotFoundException e) {
                log.warn("JWT subject {} not found in database", userEmail);
                writeAuthError(response, HttpServletResponse.SC_UNAUTHORIZED, "User not found for token subject");
                return;
            }

            if (!jwtService.isTokenValid(jwt, userDetails)) {
                log.debug("JWT invalid for user={} tokenLength={}", userEmail, jwt.length());
                writeAuthError(response, HttpServletResponse.SC_UNAUTHORIZED, "JWT invalid or expired");
                return;
            }

            Collection<? extends GrantedAuthority> authorities = userDetails.getAuthorities() != null
                    ? userDetails.getAuthorities()
                    : Collections.emptyList();

            UsernamePasswordAuthenticationToken authToken =
                    new UsernamePasswordAuthenticationToken(
                            userDetails,
                            null,
                            authorities
                    );

            authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authToken);

            log.debug("JWT authenticated user={} authorities={}", userEmail, authorities);

        } catch (ExpiredJwtException e) {
            log.debug("JWT expired for subject={} exp={}", e.getClaims().getSubject(), e.getClaims().getExpiration());
            writeAuthError(response, HttpServletResponse.SC_UNAUTHORIZED, "JWT expired");
            return;
        } catch (JwtException e) {
            log.warn("JWT error: {}", e.getMessage());
            writeAuthError(response, HttpServletResponse.SC_UNAUTHORIZED, "JWT invalid");
            return;
        } catch (Exception e) {
            log.error("Unexpected error processing JWT", e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "JWT processing failed");
            return;
        }

        Authentication afterAuth = SecurityContextHolder.getContext().getAuthentication();
        log.debug(
                "JWT filter AFTER method={} path={} authenticationPresent={} principal={} authorities={}",
                method,
                path,
                afterAuth != null,
                afterAuth != null ? afterAuth.getName() : "none",
                afterAuth != null ? afterAuth.getAuthorities() : "none"
        );
        filterChain.doFilter(request, response);
    }

    private void writeAuthError(HttpServletResponse response, int status, String message) throws IOException {
        if (response.isCommitted()) {
            return;
        }
        response.setStatus(status);
        response.setContentType("application/json");
        response.getWriter().write("{\"error\":\"" + message + "\"}");
    }
}
