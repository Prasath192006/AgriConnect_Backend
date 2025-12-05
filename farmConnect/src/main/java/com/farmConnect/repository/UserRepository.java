package com.farmConnect.repository;

import com.farmConnect.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, String> {

    // Spring Data JPA understands this method name and will automatically
    // create a query to find a user by their email.
    Optional<User> findByEmail(String email);

    // The JpaRepository already provides the findById(String id) method,
    // which is what we used in the JwtFilter. The 'String' type
    // matches the type of our Primary Key (@Id), which is firebaseUid.
}