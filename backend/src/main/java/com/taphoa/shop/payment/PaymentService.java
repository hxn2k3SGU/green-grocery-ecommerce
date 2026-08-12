package com.taphoa.shop.payment;

import com.taphoa.shop.common.exception.BadRequestException;
import com.taphoa.shop.common.exception.ResourceNotFoundException;
import com.taphoa.shop.order.Order;
import com.taphoa.shop.order.OrderRepository;
import com.taphoa.shop.order.OrderService;
import com.taphoa.shop.order.PaymentMethod;
import com.taphoa.shop.order.PaymentStatus;
import com.taphoa.shop.payment.dto.VnpayReturnResponse;
import com.taphoa.shop.payment.dto.PaymentTransactionResponse;
import com.taphoa.shop.payment.dto.PaymentRefundResponse;
import com.taphoa.shop.user.UserRepository;
import com.taphoa.shop.notification.NotificationService;
import com.taphoa.shop.returns.MerchandiseReturnRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.List;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final OrderRepository orderRepository;
    private final OrderService orderService;
    private final VnpayService vnpayService;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final PaymentRefundRepository paymentRefundRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final MerchandiseReturnRepository merchandiseReturnRepository;

    @Transactional(readOnly = true)
    public List<PaymentTransactionResponse> findTransactionsForOrder(Long orderId) {
        if (!orderRepository.existsById(orderId)) {
            throw new ResourceNotFoundException("Không tìm thấy đơn hàng");
        }
        return paymentTransactionRepository.findByOrderIdOrderByReceivedAtDesc(orderId).stream()
                .map(PaymentTransactionResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PaymentRefundResponse> findRefundsForOrder(Long orderId) {
        if (!orderRepository.existsById(orderId)) throw new ResourceNotFoundException("Không tìm thấy đơn hàng");
        return paymentRefundRepository.findByOrderIdOrderByRequestedAtDesc(orderId).stream()
                .map(PaymentRefundResponse::from).toList();
    }

    @Transactional
    public PaymentRefundResponse refund(Long orderId, Long actorId, String ipAddress) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng"));
        if (order.getPaymentMethod() != PaymentMethod.VNPAY) {
            throw new BadRequestException("Chỉ hoàn tiền qua cổng cho đơn thanh toán VNPay");
        }
        if (order.getPaymentStatus() == PaymentStatus.REFUNDED) {
            return paymentRefundRepository.findByOrderIdOrderByRequestedAtDesc(orderId).stream()
                    .filter(item -> item.getStatus() == PaymentRefundStatus.SUCCESS).findFirst()
                    .map(PaymentRefundResponse::from)
                    .orElseThrow(() -> new BadRequestException("Đơn đã được đánh dấu hoàn tiền"));
        }
        if (order.getPaymentStatus() != PaymentStatus.REFUND_PENDING) {
            throw new BadRequestException("Đơn chưa ở trạng thái chờ hoàn tiền");
        }
        PaymentTransaction payment = paymentTransactionRepository
                .findFirstByOrderIdAndStatusOrderByReceivedAtDesc(orderId, PaymentTransactionStatus.SUCCESS)
                .orElseThrow(() -> new BadRequestException("Không tìm thấy giao dịch VNPay thành công để hoàn tiền"));
        if (payment.getGatewayTransactionNo() == null || payment.getGatewayTransactionNo().isBlank()) {
            throw new BadRequestException("Giao dịch thiếu mã tham chiếu VNPay");
        }
        String requestId = java.util.UUID.randomUUID().toString().replace("-", "");
        java.math.BigDecimal refundable = order.getStatus() == com.taphoa.shop.order.OrderStatus.CANCELLED
                ? order.getTotal() : merchandiseReturnRepository.completedRefundAmount(orderId);
        java.math.BigDecimal alreadyRefunded = paymentRefundRepository.sumAmount(orderId, PaymentRefundStatus.SUCCESS);
        java.math.BigDecimal refundAmount = refundable.subtract(alreadyRefunded);
        if (refundAmount.signum() <= 0) throw new BadRequestException("Đơn không còn số tiền cần hoàn");
        PaymentRefund refund = paymentRefundRepository.save(PaymentRefund.builder()
                .order(order).requestId(requestId).gatewayTransactionNo(payment.getGatewayTransactionNo())
                .amount(refundAmount).status(PaymentRefundStatus.REQUESTED)
                .requestedBy(userRepository.getReferenceById(actorId)).build());
        try {
            VnpayService.RefundGatewayResult result = vnpayService.refund(order, payment, refundAmount, requestId,
                    ipAddress, "user-" + actorId);
            refund.setResponseCode(result.responseCode());
            refund.setGatewayMessage(result.message());
            refund.setStatus(result.success() ? PaymentRefundStatus.SUCCESS : PaymentRefundStatus.FAILED);
            refund.setCompletedAt(OffsetDateTime.now());
            if (result.success()) {
                java.math.BigDecimal totalRefunded = alreadyRefunded.add(refundAmount);
                order.setPaymentStatus(totalRefunded.compareTo(order.getTotal()) >= 0
                        ? PaymentStatus.REFUNDED : PaymentStatus.PAID);
                orderRepository.save(order);
            }
        } catch (RuntimeException ex) {
            refund.setStatus(PaymentRefundStatus.FAILED);
            refund.setGatewayMessage(ex.getMessage());
            refund.setCompletedAt(OffsetDateTime.now());
        }
        notificationService.create(order.getUser(), "REFUND_" + refund.getStatus().name(),
                "Kết quả hoàn tiền", "Yêu cầu hoàn tiền đơn " + order.getOrderCode() + ": " + refund.getStatus(),
                "/orders/" + order.getId());
        return PaymentRefundResponse.from(paymentRefundRepository.save(refund));
    }

    @Transactional(readOnly = true)
    public String createPaymentUrl(Long orderId, Long userId, String ipAddress) {
        Order order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng"));

        if (order.getPaymentMethod() != PaymentMethod.VNPAY) {
            throw new BadRequestException("Đơn hàng này không sử dụng phương thức thanh toán VNPay");
        }
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            throw new BadRequestException("Đơn hàng đã được thanh toán");
        }

        return vnpayService.buildPaymentUrl(order, ipAddress);
    }

    @Transactional
    public VnpayReturnResponse handleReturn(Map<String, String> params) {
        boolean validSignature = vnpayService.isValidSignature(params);
        String orderCode = params.get("vnp_TxnRef");

        if (!validSignature) {
            log.warn("VNPay return: invalid signature for order {}", orderCode);
            return new VnpayReturnResponse(false, orderCode, "Chữ ký không hợp lệ");
        }
        if (orderCode == null) {
            return new VnpayReturnResponse(false, null, "Thiếu mã đơn hàng");
        }

        Order order;
        try {
            order = orderService.getByOrderCodeOrThrow(orderCode);
        } catch (ResourceNotFoundException e) {
            return new VnpayReturnResponse(false, orderCode, "Không tìm thấy đơn hàng");
        }
        if (order.getPaymentMethod() != PaymentMethod.VNPAY) {
            return new VnpayReturnResponse(false, orderCode, "Đơn hàng không sử dụng VNPay");
        }
        if (!hasExpectedAmount(order, params.get("vnp_Amount"))) {
            log.warn("VNPay return: invalid amount for order {}", orderCode);
            return new VnpayReturnResponse(false, orderCode, "Số tiền thanh toán không hợp lệ");
        }

        boolean success = isSuccessfulTransaction(params);
        orderService.markPaymentResult(orderCode, success);
        recordCallback(order, params, success, PaymentCallbackSource.RETURN);

        String message = success ? "Thanh toán thành công" : "Thanh toán thất bại hoặc đã bị hủy";
        return new VnpayReturnResponse(success, orderCode, message);
    }

    @Transactional
    public Map<String, String> handleIpn(Map<String, String> params) {
        String orderCode = params.get("vnp_TxnRef");

        if (!vnpayService.isValidSignature(params)) {
            return Map.of("RspCode", "97", "Message", "Invalid Signature");
        }
        if (orderCode == null) {
            return Map.of("RspCode", "01", "Message", "Order not found");
        }

        Order order;
        try {
            order = orderService.getByOrderCodeOrThrow(orderCode);
        } catch (ResourceNotFoundException e) {
            return Map.of("RspCode", "01", "Message", "Order not found");
        }

        if (order.getPaymentMethod() != PaymentMethod.VNPAY) {
            return Map.of("RspCode", "01", "Message", "Order not found");
        }

        if (!hasExpectedAmount(order, params.get("vnp_Amount"))) {
            return Map.of("RspCode", "04", "Message", "Invalid amount");
        }

        boolean success = isSuccessfulTransaction(params);
        boolean alreadyPaid = order.getPaymentStatus() == PaymentStatus.PAID;
        orderService.markPaymentResult(orderCode, success);
        recordCallback(order, params, success, PaymentCallbackSource.IPN);

        if (alreadyPaid) {
            return Map.of("RspCode", "02", "Message", "Order already confirmed");
        }

        return Map.of("RspCode", "00", "Message", "Confirm Success");
    }

    private void recordCallback(
            Order order,
            Map<String, String> params,
            boolean success,
            PaymentCallbackSource source
    ) {
        String transactionNo = blankToNull(params.get("vnp_TransactionNo"));
        PaymentTransaction transaction = transactionNo == null
                ? null
                : paymentTransactionRepository
                        .findByProviderAndGatewayTransactionNo("VNPAY", transactionNo)
                        .orElse(null);

        OffsetDateTime now = OffsetDateTime.now();
        if (transaction == null) {
            transaction = PaymentTransaction.builder()
                    .order(order)
                    .gatewayTransactionNo(transactionNo)
                    .amount(order.getTotal())
                    .status(success ? PaymentTransactionStatus.SUCCESS : PaymentTransactionStatus.FAILED)
                    .responseCode(params.get("vnp_ResponseCode"))
                    .gatewayStatus(params.get("vnp_TransactionStatus"))
                    .bankCode(params.get("vnp_BankCode"))
                    .cardType(params.get("vnp_CardType"))
                    .paidAt(parsePayDate(params.get("vnp_PayDate")))
                    .firstCallbackSource(source)
                    .lastCallbackSource(source)
                    .receivedAt(now)
                    .lastReceivedAt(now)
                    .build();
        } else {
            // Return URL và IPN có thể cùng báo một giao dịch, nhưng kết quả đã
            // thành công thì callback lỗi đến muộn không được hạ trạng thái.
            if (transaction.getStatus() != PaymentTransactionStatus.SUCCESS && success) {
                transaction.setStatus(PaymentTransactionStatus.SUCCESS);
                transaction.setPaidAt(parsePayDate(params.get("vnp_PayDate")));
            }
            transaction.setLastCallbackSource(source);
            transaction.setLastReceivedAt(now);
            transaction.setCallbackCount(transaction.getCallbackCount() + 1);
        }
        paymentTransactionRepository.save(transaction);
    }

    private OffsetDateTime parsePayDate(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            LocalDateTime local = LocalDateTime.parse(value, DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
            return local.atZone(ZoneId.of("Asia/Ho_Chi_Minh")).toOffsetDateTime();
        } catch (RuntimeException ex) {
            log.warn("VNPay returned invalid pay date: {}", value);
            return null;
        }
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private boolean hasExpectedAmount(Order order, String vnpAmount) {
        String expectedAmount = order.getTotal().multiply(java.math.BigDecimal.valueOf(100))
                .setScale(0, java.math.RoundingMode.HALF_UP).toString();
        return vnpAmount != null && vnpAmount.equals(expectedAmount);
    }

    private boolean isSuccessfulTransaction(Map<String, String> params) {
        return "00".equals(params.get("vnp_ResponseCode"))
                && "00".equals(params.get("vnp_TransactionStatus"));
    }
}
