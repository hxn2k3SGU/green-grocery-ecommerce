package com.taphoa.shop.shipping;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface OrderShipmentRepository extends JpaRepository<OrderShipment, Long> {
    Optional<OrderShipment> findByOrderId(Long orderId);
    Optional<OrderShipment> findByOrderIdAndOrderUserId(Long orderId, Long userId);
}
