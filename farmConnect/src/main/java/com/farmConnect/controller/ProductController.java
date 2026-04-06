package com.farmConnect.controller;

import com.farmConnect.dto.ProductDTO;
import com.farmConnect.dto.ProductResponseDTO;
import com.farmConnect.model.Category;
import com.farmConnect.repository.CategoryRepository;
import com.farmConnect.service.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ProductController {

    @Autowired
    private ProductService productService;

    @Autowired
    private CategoryRepository categoryRepository;

    @PostMapping("/products")
    public ResponseEntity<ProductResponseDTO> createProduct(@RequestBody ProductDTO productDTO,
            Authentication authentication) {
        String farmerId = authentication.getName();
        return ResponseEntity.ok(productService.createProduct(productDTO, farmerId));
    }

    @PutMapping("/products/{id}")
    public ResponseEntity<ProductResponseDTO> updateProduct(@PathVariable Long id, @RequestBody ProductDTO productDTO,
            Authentication authentication) {
        String farmerId = authentication.getName();
        return ResponseEntity.ok(productService.updateProduct(id, productDTO, farmerId));
    }

    @GetMapping("/products/active")
    public ResponseEntity<List<ProductResponseDTO>> getActiveProducts() {
        return ResponseEntity.ok(productService.getActiveProducts());
    }

    @GetMapping("/products/farmer/{farmerId}")
    public ResponseEntity<List<ProductResponseDTO>> getProductsByFarmer(@PathVariable String farmerId) {
        return ResponseEntity.ok(productService.getProductsByFarmer(farmerId));
    }

    @GetMapping("/products/search")
    public ResponseEntity<List<ProductResponseDTO>> searchProducts(@RequestParam String q) {
        return ResponseEntity.ok(productService.searchProducts(q));
    }

    /**
     * Get products within a specified radius from the authenticated consumer's
     * location.
     * 
     * @param radius Maximum distance in kilometers (default: 10km)
     * @return List of nearby products sorted by distance
     */
    @GetMapping("/products/nearby")
    public ResponseEntity<List<ProductResponseDTO>> getProductsNearby(
            @RequestParam(defaultValue = "10") double radius,
            Authentication authentication) {
        String consumerId = authentication.getName();
        return ResponseEntity.ok(productService.getProductsNearby(consumerId, radius));
    }

    @GetMapping("/categories")
    public ResponseEntity<List<Category>> getCategories() {
        return ResponseEntity.ok(categoryRepository.findAll());
    }

    @DeleteMapping("/products/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long id, Authentication authentication) {
        String farmerId = authentication.getName();
        productService.deleteProduct(id, farmerId);
        return ResponseEntity.noContent().build();
    }
}
