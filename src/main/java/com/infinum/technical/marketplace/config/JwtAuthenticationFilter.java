package com.infinum.technical.marketplace.config;

import com.infinum.technical.marketplace.model.User;
import com.infinum.technical.marketplace.repository.UserRepository;
import com.infinum.technical.marketplace.service.JwtService;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtService jwtService;
    private final UserRepository userRepository;
    private static final Logger LOGGER = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    public JwtAuthenticationFilter(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        final String authorizationHeader = request.getHeader("Authorization");

        // Skip filtering if no Authorization header or doesn't start with Bearer
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }
        // Extract JWT token
        final String jwt = authorizationHeader.substring(7);

        // Extract ID from token
        final String userId;
        try {
            userId = jwtService.extractUserId(jwt);
        } catch (ExpiredJwtException e) {
            LOGGER.error("JWT token has expired: {}", e.getMessage());
            filterChain.doFilter(request, response);
            return;
        } catch (JwtException e) {
            LOGGER.error("Error parsing JWT token: {}", e.getMessage());
            filterChain.doFilter(request, response);
            return;
        }

        // If no authentication is set yet and ID exists
        if (userId != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            authenticateUser(request, jwt, userId);
            UserDetails userDetails = this.userRepository.findById(UUID.fromString(userId))
                    .orElseThrow(() -> new UsernameNotFoundException("User not found with id: " + userId));
            UsernamePasswordAuthenticationToken anAuthentication = new UsernamePasswordAuthenticationToken(
                    userDetails,
                    null,
                    userDetails.getAuthorities()
            );
            anAuthentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(anAuthentication);
            SecurityContextHolder.setContext(context);
        }
        filterChain.doFilter(request, response);
    }

    private void authenticateUser(HttpServletRequest request, String jwt, String userId) {
        try {
            // Load user from database
            User userDetails = this.userRepository.findById(UUID.fromString(userId))
                    .orElseThrow(() -> new UsernameNotFoundException("User not found with id: " + userId));

            // Checks token validity
            if (!jwtService.isTokenValid(jwt, userDetails)) {
                LOGGER.error("Invalid JWT token for user id: {}", userId);
                return;
            }

            // Create authentication token
            UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(
                    userDetails,
                    null,
                    userDetails.getAuthorities()
            );
            authenticationToken.setDetails(
                    new WebAuthenticationDetailsSource().buildDetails(request)
            );
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authenticationToken);
            SecurityContextHolder.setContext(context);

            LOGGER.info("User authenticated successfully: {}", userId);
        } catch (UsernameNotFoundException e) {
            LOGGER.error("Authentication failed: {}", e.getMessage());
        } catch (Exception e) {
            LOGGER.error("Unexpected error during authentication: {}", e.getMessage());
        }
    }
}
