package com.farmConnect.repository;

import com.farmConnect.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

        List<Product> findAllByFarmer_FirebaseUid(String farmerId);

        List<Product> findAllByCategory_Id(Integer categoryId);

        @Query("SELECT p FROM Product p WHERE " +
                        "(LOWER(p.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
                        "LOWER(p.description) LIKE LOWER(CONCAT('%', :keyword, '%'))) AND " +
                        "p.status = 'ACTIVE'")
        List<Product> searchProducts(@Param("keyword") String keyword);

        @Query("SELECT p FROM Product p WHERE p.status = 'ACTIVE' AND p.stockQuantity > 0")
        List<Product> findActiveProducts();

        /**
         * Find active products within a specified radius (in km) from a given point.
         * Uses MySQL 8 ST_Distance_Sphere for accurate geospatial calculation.
         * Returns products sorted by distance (nearest first).
         */
        @Query(value = """
                        SELECT p.*,
                               ST_Distance_Sphere(p.geo_location, ST_GeomFromText(CONCAT('POINT(', :longitude, ' ', :latitude, ')'), 4326)) / 1000 AS distance_km
                        FROM products p
                        WHERE p.status = 'ACTIVE'
                          AND p.stock_quantity > 0
                          AND p.geo_location IS NOT NULL
                          AND ST_Distance_Sphere(p.geo_location, ST_GeomFromText(CONCAT('POINT(', :longitude, ' ', :latitude, ')'), 4326)) / 1000 <= :maxDistanceKm
                        ORDER BY distance_km ASC
                        """, nativeQuery = true)
        List<Product> findProductsWithinRadius(
                        @Param("latitude") double latitude,
                        @Param("longitude") double longitude,
                        @Param("maxDistanceKm") double maxDistanceKm);
}
