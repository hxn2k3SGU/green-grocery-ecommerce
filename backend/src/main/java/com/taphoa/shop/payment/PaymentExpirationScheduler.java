package com.taphoa.shop.payment;

import com.taphoa.shop.order.OrderRepository;
import com.taphoa.shop.order.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentExpirationScheduler {
    private static final int BATCH_SIZE = 100;

    private final OrderRepository orderRepository;
    private final OrderService orderService;

    @Scheduled(fixedDelayString = "${app.vnpay.expiration-scan-ms:60000}")
    public void expirePendingPayments() {
        OffsetDateTime now = OffsetDateTime.now();
        var ids = orderRepository.findExpiredUnpaidVnpayOrderIds(now, PageRequest.of(0, BATCH_SIZE));
        int expired = 0;
        for (Long id : ids) {
            if (orderService.expireUnpaidVnpayOrder(id, now)) expired++;
        }
        if (expired > 0) log.info("Expired {} unpaid VNPay order(s)", expired);
    }
}
