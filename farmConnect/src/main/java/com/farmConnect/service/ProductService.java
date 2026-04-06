package com.farmConnect.service;

import com.farmConnect.dto.ProductDTO;
import com.farmConnect.dto.ProductResponseDTO;
import com.farmConnect.model.*;
import com.farmConnect.repository.CategoryRepository;
import com.farmConnect.repository.AddressRepository;
import com.farmConnect.repository.ProductRepository;
import com.farmConnect.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ProductService {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private AddressRepository addressRepository;

    @Transactional
    public ProductResponseDTO createProduct(ProductDTO productDTO, String farmerId) {
        User farmer = userRepository.findById(farmerId)
                .orElseThrow(() -> new RuntimeException("Farmer not found"));

        if (farmer.getRole() != Role.FARMER) {
            throw new RuntimeException("User is not authorized to create products");
        }

        // Fetch farmer's default address and tag it on the product for distance
        // filtering
        Address farmerAddress = addressRepository
                .findByUser_FirebaseUid(farmerId)
                .stream()
                .filter(Address::getIsDefault)
                .findFirst()
                .orElse(null);

        Category category = categoryRepository.findById(productDTO.getCategoryId())
                .orElseThrow(() -> new RuntimeException("Category not found"));

        Product product = new Product();
        product.setFarmer(farmer);
        product.setCategory(category);
        product.setTitle(productDTO.getTitle());
        product.setDescription(productDTO.getDescription());
        product.setPricePerUnit(productDTO.getPricePerUnit());
        product.setUnit(productDTO.getUnit());
        product.setStockQuantity(productDTO.getStockQuantity());
        product.setImageIds(productDTO.getImageIds());
        product.setIsPerishable(productDTO.getIsPerishable());
        product.setHarvestDate(productDTO.getHarvestDate());
        product.setLocation(productDTO.getLocation());

        // Tag product with farmer's GPS coords (enables distance filtering for
        // consumers)
        if (farmerAddress != null && farmerAddress.getLocation() != null) {
            product.setGeoLocation(farmerAddress.getLocation());
        }

        product.setStatus(ProductStatus.ACTIVE);

        Product savedProduct = productRepository.save(product);
        return mapToResponseDTO(savedProduct);
    }

    @Transactional
    public ProductResponseDTO updateProduct(Long productId, ProductDTO productDTO, String farmerId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found"));

        if (!product.getFarmer().getFirebaseUid().equals(farmerId)) {
            throw new RuntimeException("Unauthorized: You can only edit your own products");
        }

        Category category = categoryRepository.findById(productDTO.getCategoryId())
                .orElseThrow(() -> new RuntimeException("Category not found"));

        product.setCategory(category);
        product.setTitle(productDTO.getTitle());
        product.setDescription(productDTO.getDescription());
        product.setPricePerUnit(productDTO.getPricePerUnit());
        product.setUnit(productDTO.getUnit());
        product.setStockQuantity(productDTO.getStockQuantity());
        product.setIsPerishable(productDTO.getIsPerishable());
        product.setHarvestDate(productDTO.getHarvestDate());
        product.setLocation(productDTO.getLocation());

        // Check if new images are provided. If empty or null, we might decide to keep
        // old ones
        // But typically a DTO carries the full intended state.
        // Let's assume frontend sends the full list of IDs (old + new).
        if (productDTO.getImageIds() != null) {
            product.setImageIds(productDTO.getImageIds());
        }

        Product updatedProduct = productRepository.save(product);
        return mapToResponseDTO(updatedProduct);
    }

    @Transactional
    public void updateStock(Long productId, BigDecimal quantityDeducted) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found"));

        BigDecimal newStock = product.getStockQuantity().subtract(quantityDeducted);
        if (newStock.compareTo(BigDecimal.ZERO) < 0) {
            throw new RuntimeException("Insufficient stock");
        }

        product.setStockQuantity(newStock);

        if (newStock.compareTo(BigDecimal.ZERO) == 0) {
            product.setStatus(ProductStatus.SOLD_OUT);
        }

        productRepository.save(product);
    }

    public List<ProductResponseDTO> getProductsByFarmer(String farmerId) {
        return productRepository.findAllByFarmer_FirebaseUid(farmerId).stream()
                .map(this::mapToResponseDTO)
                .collect(Collectors.toList());
    }

    public List<ProductResponseDTO> getActiveProducts() {
        return productRepository.findActiveProducts().stream()
                .map(this::mapToResponseDTO)
                .collect(Collectors.toList());
    }

    public List<ProductResponseDTO> searchProducts(String keyword) {
        return productRepository.searchProducts(keyword).stream()
                .map(this::mapToResponseDTO)
                .collect(Collectors.toList());
    }

    public List<ProductResponseDTO> getProductsNearby(String consumerUid, double maxDistanceKm) {
        // 1. Get consumer's default address
        List<com.farmConnect.model.Address> allAddresses = addressRepository
                .findByUser_FirebaseUid(consumerUid);

        System.out.println("DEBUG: Found " + allAddresses.size() + " addresses for user " + consumerUid);
        for (com.farmConnect.model.Address addr : allAddresses) {
            System.out.println("  Address ID: " + addr.getId() + ", isDefault: " + addr.getIsDefault() +
                    ", hasLocation: " + (addr.getLocation() != null));
        }

        com.farmConnect.model.Address consumerAddress = allAddresses
                .stream()
                .filter(com.farmConnect.model.Address::getIsDefault)
                .findFirst()
                .orElse(null);

        if (consumerAddress == null) {
            System.out.println("DEBUG: No default address found for user " + consumerUid);
            throw new RuntimeException("Please set a default address with location to filter by distance");
        }

        if (consumerAddress.getLocation() == null) {
            System.out.println("DEBUG: Default address exists but has no location coordinates");
            throw new RuntimeException("Please set a default address with location to filter by distance");
        }

        double lat = consumerAddress.getLocation().getY();
        double lon = consumerAddress.getLocation().getX();

        // 2. Query products within radius — fallback to all products if geo_location
        // column doesn't exist yet in the database
        try {
            List<Product> products = productRepository.findProductsWithinRadius(lat, lon, maxDistanceKm);
            return products.stream()
                    .map(this::mapToResponseDTO)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            System.out.println("WARN: Geo query failed (" + e.getMessage() + "), falling back to all products. " +
                    "Add 'geo_location' column to products table to enable distance filtering.");
            return getActiveProducts();
        }
    }

    private ProductResponseDTO mapToResponseDTO(Product product) {
        ProductResponseDTO dto = new ProductResponseDTO();
        dto.setId(product.getId());
        dto.setFarmerName(product.getFarmer().getDisplayName());
        dto.setFarmerId(product.getFarmer().getFirebaseUid());
        dto.setCategoryName(product.getCategory().getName());
        dto.setTitle(product.getTitle());
        dto.setDescription(product.getDescription());
        dto.setPricePerUnit(product.getPricePerUnit());
        dto.setUnit(product.getUnit());
        dto.setStockQuantity(product.getStockQuantity());
        dto.setImageIds(product.getImageIds());
        dto.setIsPerishable(product.getIsPerishable());
        dto.setHarvestDate(product.getHarvestDate());
        dto.setLocation(product.getLocation());
        dto.setStatus(product.getStatus());
        dto.setCreatedAt(product.getCreatedAt());

        // Simple logic for low stock (e.g. less than 10 units)
        dto.setIsLowStock(product.getStockQuantity().compareTo(new BigDecimal("10")) < 0);

        return dto;
    }

    @Transactional
    public void deleteProduct(Long productId, String farmerId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found"));

        if (!product.getFarmer().getFirebaseUid().equals(farmerId)) {
            throw new RuntimeException("Unauthorized: You can only delete your own products");
        }

        productRepository.delete(product);
    }
}
