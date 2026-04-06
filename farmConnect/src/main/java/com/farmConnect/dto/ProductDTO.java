package com.farmConnect.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
public class ProductDTO {
    private String title;
    private String description;
    private BigDecimal pricePerUnit;
    private String unit;
    private BigDecimal stockQuantity;
    private List<Long> imageIds;
    private Boolean isPerishable;
    private String harvestDate;
    private String location;
    private Integer categoryId;
}
