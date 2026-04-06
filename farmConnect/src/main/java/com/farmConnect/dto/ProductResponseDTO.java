package com.farmConnect.dto;

import com.farmConnect.model.ProductStatus;
import lombok.Data;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.List;

@Data
public class ProductResponseDTO {
    private Long id;
    private String farmerName;
    private String farmerId;
    private String categoryName;
    private String title;
    private String description;
    private BigDecimal pricePerUnit;
    private String unit;
    private BigDecimal stockQuantity;
    private List<Long> imageIds;
    private Boolean isPerishable;
    private String harvestDate;
    private String location;
    private ProductStatus status;
    private Timestamp createdAt;
    private Boolean isLowStock; // Calculated field
}
