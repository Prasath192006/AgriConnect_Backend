package com.farmConnect.dto;

import com.farmConnect.model.OrderStatus;
import lombok.Data;
import java.math.BigDecimal;
import java.sql.Timestamp;

@Data
public class OrderSummaryDTO {
    private Long id;
    private String consumerName;
    private String farmerName;
    private BigDecimal totalAmount;
    private OrderStatus status;
    private Timestamp createdAt;
}
