package com.farmConnect.security;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseToken;
import com.farmConnect.repository.UserRepository;
import com.farmConnect.model.User;
import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

// Using 'jakarta' imports for Spring Boot 3+
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Component
public class JwtFilter extends OncePerRequestFilter {

    @Autowired
    private UserRepository userRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        final String authorizationHeader = request.getHeader("Authorization");
        FirebaseToken decodedToken = null;

        if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
            String idToken = authorizationHeader.substring(7);
            try {
                // This gets the default FirebaseApp instance initialized in FirebaseConfig.java
                decodedToken = FirebaseAuth.getInstance().verifyIdToken(idToken);
            } catch (Exception e) {
                logger.error("Firebase token verification failed", e);
            }
        }

        if (decodedToken != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            String uid = decodedToken.getUid();

            // FIXED: Read role from database instead of token claims
            List<GrantedAuthority> authorities = new ArrayList<>();

            // Look up user in database
            Optional<User> userOpt = userRepository.findById(uid);
            if (userOpt.isPresent()) {
                User user = userOpt.get();
                // Add role as authority
                authorities.add(new SimpleGrantedAuthority(user.getRole().name()));
            }

            // Create the auth token (UID is the principal)
            UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                    uid, null, authorities);

            SecurityContextHolder.getContext().setAuthentication(authToken);
        }

        filterChain.doFilter(request, response);
    }
}