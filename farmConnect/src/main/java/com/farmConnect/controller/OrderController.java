package com.farmConnect.controller;

import com.farmConnect.dto.OrderRequestDTO;
import com.farmConnect.dto.OrderResponseDTO;
import com.farmConnect.dto.OrderItemResponseDTO;
import com.farmConnect.model.Order;
import com.farmConnect.model.OrderStatus;
import com.farmConnect.service.OrderService;
import com.farmConnect.dto.OrderResponseDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    @Autowired
    private OrderService orderService;

    @PostMapping
    public ResponseEntity<List<OrderResponseDTO>> createOrder(@RequestBody OrderRequestDTO orderRequestDTO,
            Authentication authentication) {
        String consumerId = authentication.getName();
        List<Order> orders = orderService.createOrder(orderRequestDTO, consumerId);
        return ResponseEntity.ok(orders.stream().map(this::mapToDTO).collect(java.util.stream.Collectors.toList()));
    }

    @GetMapping("/consumer/{consumerId}")
    public ResponseEntity<List<OrderResponseDTO>> getOrdersForConsumer(@PathVariable String consumerId,
            Authentication authentication) {
        // ideally checking if authentication.getName().equals(consumerId)
        List<Order> orders = orderService.getOrdersForConsumer(consumerId);
        return ResponseEntity.ok(orders.stream().map(this::mapToDTO).collect(java.util.stream.Collectors.toList()));
    }

    @GetMapping("/farmer/{farmerId}")
    public ResponseEntity<List<OrderResponseDTO>> getOrdersForFarmer(@PathVariable String farmerId) {
        List<Order> orders = orderService.getOrdersForFarmer(farmerId);
        return ResponseEntity.ok(orders.stream().map(this::mapToDTO).collect(java.util.stream.Collectors.toList()));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<OrderResponseDTO> updateOrderStatus(@PathVariable Long id, @RequestParam OrderStatus status,
            Authentication authentication) {
        String userId = authentication.getName();
        Order order = orderService.updateOrderStatus(id, status, userId);
        return ResponseEntity.ok(mapToDTO(order));
    }

    private OrderResponseDTO mapToDTO(Order order) {
        OrderResponseDTO dto = new OrderResponseDTO();
        dto.setId(order.getId());
        dto.setConsumerName(order.getConsumer().getDisplayName()); // Assuming displayName exists
        dto.setFarmerName(order.getFarmer().getDisplayName());
        dto.setTotalAmount(order.getTotalAmount());
        dto.setStatus(order.getStatus().name());
        dto.setCreatedAt(order.getCreatedAt().toString());

        com.farmConnect.dto.AddressDTO addressDTO = new com.farmConnect.dto.AddressDTO();
        addressDTO.setId(order.getDeliveryAddress().getId());
        addressDTO.setAddressLine(order.getDeliveryAddress().getAddressLine());
        addressDTO.setCity(order.getDeliveryAddress().getCity());
        addressDTO.setPincode(order.getDeliveryAddress().getPincode());
        // Map other address fields as needed or use a mapper
        dto.setDeliveryAddress(addressDTO);

        java.util.List<com.farmConnect.dto.OrderItemResponseDTO> items = order.getOrderItems().stream().map(item -> {
            com.farmConnect.dto.OrderItemResponseDTO itemDTO = new com.farmConnect.dto.OrderItemResponseDTO();
            itemDTO.setId(item.getId());
            itemDTO.setProductId(item.getProduct().getId());
            itemDTO.setProductName(item.getProduct().getTitle());
            itemDTO.setQuantity(item.getQuantity());
            itemDTO.setPriceAtPurchase(item.getPriceAtPurchase());
            return itemDTO;
        }).collect(java.util.stream.Collectors.toList());

        dto.setItems(items);
        return dto;
    }
}
