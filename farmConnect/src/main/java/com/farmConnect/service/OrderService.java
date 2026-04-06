package com.farmConnect.service;

import com.farmConnect.dto.OrderItemDTO;
import com.farmConnect.dto.OrderRequestDTO;
import com.farmConnect.model.*;
import com.farmConnect.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class OrderService {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AddressRepository addressRepository;

    @Autowired
    private ProductService productService;

    @Transactional
    public List<Order> createOrder(OrderRequestDTO request, String consumerId) {
        User consumer = userRepository.findById(consumerId)
                .orElseThrow(() -> new RuntimeException("Consumer not found"));

        Address deliveryAddress = addressRepository.findById(request.getDeliveryAddressId())
                .orElseThrow(() -> new RuntimeException("Address not found"));

        if (!deliveryAddress.getUser().getFirebaseUid().equals(consumerId)) {
            throw new RuntimeException("Address does not belong to user");
        }

        // Group items by farmer
        java.util.Map<String, List<OrderItemDTO>> itemsByFarmer = new java.util.HashMap<>();

        for (OrderItemDTO itemDTO : request.getItems()) {
            Product product = productRepository.findById(itemDTO.getProductId())
                    .orElseThrow(() -> new RuntimeException("Product not found"));
            String farmerId = product.getFarmer().getFirebaseUid();
            itemsByFarmer.computeIfAbsent(farmerId, k -> new ArrayList<>()).add(itemDTO);
        }

        List<Order> createdOrders = new ArrayList<>();

        for (java.util.Map.Entry<String, List<OrderItemDTO>> entry : itemsByFarmer.entrySet()) {
            String farmerId = entry.getKey();
            List<OrderItemDTO> farmerItemsDTO = entry.getValue();

            User farmer = userRepository.findById(farmerId)
                    .orElseThrow(() -> new RuntimeException("Farmer not found: " + farmerId));

            Order order = new Order();
            order.setConsumer(consumer);
            order.setDeliveryAddress(deliveryAddress);
            order.setFarmer(farmer);
            order.setStatus(OrderStatus.PENDING);
            order.setTotalAmount(BigDecimal.ZERO);

            List<OrderItem> orderItems = new ArrayList<>();
            BigDecimal totalAmount = BigDecimal.ZERO;

            for (OrderItemDTO itemDTO : farmerItemsDTO) {
                Product product = productRepository.findById(itemDTO.getProductId())
                        .orElseThrow(() -> new RuntimeException("Product not found")); // Should be cached ideally

                // Deduct Stock
                productService.updateStock(product.getId(), itemDTO.getQuantity());

                // Create Order Item
                OrderItem orderItem = new OrderItem();
                orderItem.setProduct(product);
                orderItem.setQuantity(itemDTO.getQuantity());
                orderItem.setPriceAtPurchase(product.getPricePerUnit());
                orderItem.setOrder(order);

                BigDecimal lineTotal = product.getPricePerUnit().multiply(itemDTO.getQuantity());
                totalAmount = totalAmount.add(lineTotal);

                orderItems.add(orderItem);
            }

            order.setTotalAmount(totalAmount);
            order.setOrderItems(orderItems); // Set list for potential cascading if configured, but manual save below
                                             // logic is fine too

            Order savedOrder = orderRepository.save(order);
            // Since CascadeType.ALL is likely on orderItems (checked model: yes), saving
            // order saves items.
            createdOrders.add(savedOrder);
        }

        return createdOrders;
    }

    @Transactional
    public Order updateOrderStatus(Long orderId, OrderStatus newStatus, String userId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Authorization Logic
        // Farmer can: PENDING -> CONFIRMED -> SHIPPED
        // Consumer can: SHIPPED -> DELIVERED
        // Either can: CANCELLED (depending on current status, but simple logic for now)

        boolean isFarmer = order.getFarmer().getFirebaseUid().equals(userId);
        boolean isConsumer = order.getConsumer().getFirebaseUid().equals(userId);

        if (!isFarmer && !isConsumer) {
            throw new RuntimeException("Unauthorized");
        }

        if (isFarmer) {
            if (newStatus == OrderStatus.CONFIRMED && order.getStatus() == OrderStatus.PENDING) {
                order.setStatus(newStatus);
            } else if (newStatus == OrderStatus.SHIPPED && order.getStatus() == OrderStatus.CONFIRMED) {
                order.setStatus(newStatus);
            } else if (newStatus == OrderStatus.CANCELLED && order.getStatus() != OrderStatus.DELIVERED) {
                // Logic to restore stock could go here
                order.setStatus(newStatus);
            } else {
                throw new RuntimeException("Invalid status transition for Farmer");
            }
        } else { // isConsumer
            if (newStatus == OrderStatus.DELIVERED && order.getStatus() == OrderStatus.SHIPPED) {
                order.setStatus(newStatus);
            } else if (newStatus == OrderStatus.CANCELLED && order.getStatus() == OrderStatus.PENDING) {
                // Logic to restore stock could go here
                order.setStatus(newStatus);
            } else {
                throw new RuntimeException("Invalid status transition for Consumer");
            }
        }

        return orderRepository.save(order);
    }

    public List<Order> getOrdersForConsumer(String consumerId) {
        return orderRepository.findByConsumer_FirebaseUid(consumerId);
    }

    public List<Order> getOrdersForFarmer(String farmerId) {
        return orderRepository.findByFarmer_FirebaseUid(farmerId);
    }
}
