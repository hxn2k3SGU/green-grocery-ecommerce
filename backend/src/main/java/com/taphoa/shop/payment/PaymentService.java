package com.taphoa.shop.payment;

import com.taphoa.shop.common.exception.BadRequestException;
import com.taphoa.shop.common.exception.ResourceNotFoundException;
import com.taphoa.shop.order.Order;
import com.taphoa.shop.order.OrderRepository;
import com.taphoa.shop.order.OrderService;
import com.taphoa.shop.order.PaymentMethod;
import com.taphoa.shop.order.PaymentStatus;
import com.taphoa.shop.payment.dto.VnpayReturnResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final OrderRepository orderRepository;
    private final OrderService orderService;
    private final VnpayService vnpayService;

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

        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            return Map.of("RspCode", "02", "Message", "Order already confirmed");
        }
        if (order.getPaymentMethod() != PaymentMethod.VNPAY) {
            return Map.of("RspCode", "01", "Message", "Order not found");
        }

        if (!hasExpectedAmount(order, params.get("vnp_Amount"))) {
            return Map.of("RspCode", "04", "Message", "Invalid amount");
        }

        boolean success = isSuccessfulTransaction(params);
        orderService.markPaymentResult(orderCode, success);

        return Map.of("RspCode", "00", "Message", "Confirm Success");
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
