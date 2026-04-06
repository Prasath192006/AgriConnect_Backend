package com.farmConnect.repository;

import com.farmConnect.model.Address;
import org.locationtech.jts.geom.Point;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AddressRepository extends JpaRepository<Address, Long> {

    List<Address> findByUser_FirebaseUid(String userId);

    @Query(value = "SELECT * FROM addresses a WHERE ST_Distance_Sphere(a.location, :userLocation) <= :distanceInMeters", nativeQuery = true)
    List<Address> findNearestAddresses(@Param("userLocation") Point userLocation,
            @Param("distanceInMeters") double distanceInMeters);
}
