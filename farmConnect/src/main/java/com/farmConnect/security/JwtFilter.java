package com.farmConnect.security;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseToken;
// --- REMOVED ---
// import com.farmConnect.repository.UserRepository;
// import com.farmConnect.model.User;
// import org.springframework.beans.factory.annotation.Autowired;
// import java.util.Optional;
// --- END ---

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

@Component
public class JwtFilter extends OncePerRequestFilter {

    // --- REMOVED DATABASE DEPENDENCY ---
    // @Autowired
    // private UserRepository userRepository;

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

            // --- CRITICAL FIX: READ ROLE FROM TOKEN, NOT DATABASE ---
            // 1. Get the "role" claim we set during registration
            String role = (String) decodedToken.getClaims().get("role");
            List<GrantedAuthority> authorities = new ArrayList<>();

            // 2. Add the role to Spring Security's authorities
            if (role != null) {
                authorities.add(new SimpleGrantedAuthority(role));
            }
            // --- END OF FIX ---

            // 3. Create the auth token (UID is the principal, no DB query needed)
            UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                    uid, null, authorities); // Pass the authorities (roles)

            SecurityContextHolder.getContext().setAuthentication(authToken);
        }

        filterChain.doFilter(request, response);
    }
}