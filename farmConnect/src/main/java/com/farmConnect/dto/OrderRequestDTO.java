package com.farmConnect.dto;

import lombok.Data;
import java.util.List;

@Data
public class OrderRequestDTO {
    private List<OrderItemDTO> items;
    private Long deliveryAddressId;
}
