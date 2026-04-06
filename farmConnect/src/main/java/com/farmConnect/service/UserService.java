package com.farmConnect.service;

import com.farmConnect.model.Address;
import com.farmConnect.model.User;
import com.farmConnect.repository.AddressRepository;
import com.farmConnect.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AddressRepository addressRepository;

    @Transactional
    public User updateProfile(String userId, String displayName, String phone, Long profileImageId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (displayName != null)
            user.setDisplayName(displayName);
        if (phone != null)
            user.setPhone(phone);
        if (profileImageId != null)
            user.setProfileImageId(profileImageId);

        return userRepository.save(user);
    }

    @Transactional
    public Address addAddress(String userId, com.farmConnect.dto.AddressDTO addressDTO) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Address address = new Address();
        address.setUser(user);
        address.setAddressLine(addressDTO.getAddressLine());
        address.setCity(addressDTO.getCity());
        address.setPincode(addressDTO.getPincode());
        address.setIsDefault(addressDTO.getIsDefault());

        // Handle Location if present
        if (addressDTO.getLatitude() != null && addressDTO.getLongitude() != null) {
            org.locationtech.jts.geom.GeometryFactory geometryFactory = new org.locationtech.jts.geom.GeometryFactory(
                    new org.locationtech.jts.geom.PrecisionModel(), 4326);
            org.locationtech.jts.geom.Point point = geometryFactory.createPoint(
                    new org.locationtech.jts.geom.Coordinate(addressDTO.getLongitude(), addressDTO.getLatitude()));
            address.setLocation(point);
        }

        if (Boolean.TRUE.equals(address.getIsDefault())) {
            // Unset other defaults
            List<Address> addresses = addressRepository.findByUser_FirebaseUid(userId);
            for (Address a : addresses) {
                if (Boolean.TRUE.equals(a.getIsDefault())) {
                    a.setIsDefault(false);
                    addressRepository.save(a);
                }
            }
        } else {
            // If this is the FIRST address, make it default automatically?
            List<Address> addresses = addressRepository.findByUser_FirebaseUid(userId);
            if (addresses.isEmpty()) {
                address.setIsDefault(true);
            }
        }

        return addressRepository.save(address);
    }

    @Autowired
    private com.farmConnect.repository.OrderRepository orderRepository;

    @Transactional
    public void deleteAddress(String userId, Long addressId) {
        System.out.println("Deleting address: " + addressId + " for user: " + userId);
        Address address = addressRepository.findById(addressId)
                .orElseThrow(() -> new RuntimeException("Address not found"));

        if (!address.getUser().getFirebaseUid().equals(userId)) {
            throw new RuntimeException("Unauthorized: Address does not belong to user");
        }

        // Check for dependency
        if (orderRepository.existsByDeliveryAddress_Id(addressId)) {
            throw new RuntimeException("Cannot delete address. It is used in existing orders.");
        }

        addressRepository.delete(address);
        System.out.println("Address deleted successfully");
    }

    @Transactional
    public void setDefaultAddress(String userId, Long addressId) {
        System.out.println("Setting default address: " + addressId + " for user: " + userId);
        Address address = addressRepository.findById(addressId)
                .orElseThrow(() -> new RuntimeException("Address not found"));

        if (!address.getUser().getFirebaseUid().equals(userId)) {
            throw new RuntimeException("Unauthorized: Address does not belong to user");
        }

        // Unset old default
        List<Address> addresses = addressRepository.findByUser_FirebaseUid(userId);
        for (Address a : addresses) {
            if (Boolean.TRUE.equals(a.getIsDefault())) {
                a.setIsDefault(false);
                addressRepository.save(a);
            }
        }

        // Set new default
        address.setIsDefault(true);
        addressRepository.save(address);
        System.out.println("Default address set successfully");
    }
}
