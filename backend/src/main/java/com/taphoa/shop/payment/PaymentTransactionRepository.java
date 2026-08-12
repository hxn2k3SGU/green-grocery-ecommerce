package com.taphoa.shop.payment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;
import java.util.Optional;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {
    Optional<PaymentTransaction> findByProviderAndGatewayTransactionNo(String provider, String gatewayTransactionNo);
    List<PaymentTransaction> findByOrderIdOrderByReceivedAtDesc(Long orderId);
    Optional<PaymentTransaction> findFirstByOrderIdAndStatusOrderByReceivedAtDesc(
            Long orderId, PaymentTransactionStatus status);
}
