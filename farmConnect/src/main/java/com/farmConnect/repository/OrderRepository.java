package com.farmConnect.repository;

import com.farmConnect.model.Order;
import com.farmConnect.model.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByConsumer_FirebaseUid(String consumerId);

    List<Order> findByFarmer_FirebaseUid(String farmerId);

    List<Order> findByStatusAndFarmer_FirebaseUid(OrderStatus status, String farmerId);

    boolean existsByDeliveryAddress_Id(Long addressId);
}
