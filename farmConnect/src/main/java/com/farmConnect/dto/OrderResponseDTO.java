package com.farmConnect.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
public class OrderResponseDTO {
    private Long id;
    private String consumerName;
    private String farmerName;
    private BigDecimal totalAmount;
    private String status;
    private AddressDTO deliveryAddress;
    private String createdAt;
    private List<OrderItemResponseDTO> items;
}
