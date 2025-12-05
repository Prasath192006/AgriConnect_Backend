package com.farmConnect.controller;

import com.farmConnect.model.Role;
import com.farmConnect.model.User;
import com.farmConnect.repository.UserRepository;
// --- NEW IMPORTS ---
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Map; // <-- NEW IMPORT

// DTO for registration
// Using a record for a simple, immutable data object
record RegistrationRequest(String email, Role role, String displayName) {}

@RestController
@RequestMapping("/api/users")
public class UserController {

    @Autowired
    private UserRepository userRepository;

    // --- NEW: Inject FirebaseAuth ---
    @Autowired
    private FirebaseAuth firebaseAuth;

    @PostMapping("/register")
    public ResponseEntity<?> registerUser(@RequestBody RegistrationRequest request, Principal principal) {
        String uid = principal.getName();
        System.out.println("Registering user with UID: " + uid);

        // 1. Create and save the user in MySQL
        User newUser = new User();
        newUser.setFirebaseUid(uid);
        newUser.setEmail(request.email());
        newUser.setRole(request.role()); // Use the Role enum
        newUser.setDisplayName(request.displayName());
        User savedUser = userRepository.save(newUser);

        // --- NEW: SET CUSTOM CLAIM IN FIREBASE ---
        try {
            // 2. Set the "role" claim to be part of the user's token
            Map<String, Object> claims = Map.of("role", request.role().name());
            firebaseAuth.setCustomUserClaims(uid, claims);
            System.out.println("Successfully set custom claim for UID: " + uid);
        } catch (FirebaseAuthException e) {
            // This is a critical error, you may want to handle it more robustly
            // (e.g., delete the user from MySQL to allow a retry)
            System.err.println("Error setting custom claims: " + e.getMessage());
            return ResponseEntity.status(500).body("Error setting user role.");
        }
        // --- END OF NEW LOGIC ---

        return ResponseEntity.ok(savedUser);
    }

    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(Principal principal) {
        String uid = principal.getName();
        User user = userRepository.findById(uid)
                .orElseThrow(() -> new RuntimeException("User profile not found in MySQL"));

        return ResponseEntity.ok(user);
    }
}