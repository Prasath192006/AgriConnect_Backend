package com.farmConnect.controller;

import com.farmConnect.model.Address;
import com.farmConnect.model.User;
import com.farmConnect.repository.AddressRepository;
import com.farmConnect.repository.UserRepository;
import com.farmConnect.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AddressRepository addressRepository;

    @PutMapping("/{id}")
    public ResponseEntity<User> updateProfile(@PathVariable String id, @RequestBody Map<String, Object> payload,
            Authentication authentication) {
        if (!authentication.getName().equals(id)) {
            return ResponseEntity.status(403).build();
        }

        Long profileImageId = null;
        if (payload.get("profileImageId") != null) {
            Object imgIdObj = payload.get("profileImageId");
            if (imgIdObj instanceof Number) {
                profileImageId = ((Number) imgIdObj).longValue();
            } else if (imgIdObj instanceof String) {
                try {
                    profileImageId = Long.parseLong((String) imgIdObj);
                } catch (NumberFormatException e) {
                    // Ignore or handle
                }
            }
        }

        return ResponseEntity.ok(userService.updateProfile(id,
                (String) payload.get("displayName"),
                (String) payload.get("phone"),
                profileImageId));
    }

    @PostMapping("/{id}/addresses")
    public ResponseEntity<Address> addAddress(@PathVariable String id,
            @RequestBody com.farmConnect.dto.AddressDTO addressDTO,
            Authentication authentication) {
        if (!authentication.getName().equals(id)) {
            return ResponseEntity.status(403).build();
        }
        return ResponseEntity.ok(userService.addAddress(id, addressDTO));
    }

    @GetMapping("/{id}/addresses")
    public ResponseEntity<List<com.farmConnect.dto.AddressDTO>> getAddresses(@PathVariable String id,
            Authentication authentication) {
        if (!authentication.getName().equals(id)) {
            return ResponseEntity.status(403).build();
        }
        List<Address> addresses = addressRepository.findByUser_FirebaseUid(id);

        List<com.farmConnect.dto.AddressDTO> dtos = addresses.stream().map(address -> {
            com.farmConnect.dto.AddressDTO dto = new com.farmConnect.dto.AddressDTO();
            dto.setId(address.getId());
            dto.setAddressLine(address.getAddressLine());
            dto.setCity(address.getCity());
            dto.setPincode(address.getPincode());
            dto.setIsDefault(address.getIsDefault());
            if (address.getLocation() != null) {
                dto.setLatitude(address.getLocation().getY());
                dto.setLongitude(address.getLocation().getX());
            }
            return dto;
        }).collect(java.util.stream.Collectors.toList());

        return ResponseEntity.ok(dtos);
    }

    @DeleteMapping("/{id}/addresses/{addressId}")
    public ResponseEntity<Void> deleteAddress(@PathVariable String id, @PathVariable Long addressId,
            Authentication authentication) {
        if (!authentication.getName().equals(id)) {
            return ResponseEntity.status(403).build();
        }
        userService.deleteAddress(id, addressId);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/addresses/{addressId}/default")
    public ResponseEntity<Void> setDefaultAddress(@PathVariable String id, @PathVariable Long addressId,
            Authentication authentication) {
        if (!authentication.getName().equals(id)) {
            return ResponseEntity.status(403).build();
        }
        userService.setDefaultAddress(id, addressId);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/me")
    public ResponseEntity<User> getCurrentUser(Authentication authentication) {
        return ResponseEntity.ok(userRepository.findById(authentication.getName()).orElseThrow());
    }
}