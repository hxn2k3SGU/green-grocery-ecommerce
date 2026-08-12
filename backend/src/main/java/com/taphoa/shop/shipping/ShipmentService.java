package com.taphoa.shop.shipping;

import com.taphoa.shop.common.exception.BadRequestException;
import com.taphoa.shop.common.exception.ResourceNotFoundException;
import com.taphoa.shop.order.*;
import com.taphoa.shop.shipping.dto.*;
import com.taphoa.shop.user.UserRepository;
import com.taphoa.shop.notification.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.OffsetDateTime;

@Service @RequiredArgsConstructor
public class ShipmentService {
    private final OrderShipmentRepository repository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    @Transactional(readOnly = true)
    public ShipmentResponse findForCustomer(Long orderId, Long userId) {
        return repository.findByOrderIdAndOrderUserId(orderId, userId).map(ShipmentResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Chưa có thông tin vận chuyển"));
    }

    @Transactional(readOnly = true)
    public ShipmentResponse findForAdmin(Long orderId) {
        return repository.findByOrderId(orderId).map(ShipmentResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Chưa có thông tin vận chuyển"));
    }

    @Transactional
    public ShipmentResponse save(Long orderId, ShipmentRequest request, Long actorId) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng"));
        if (order.getChannel() != OrderChannel.ONLINE) throw new BadRequestException("Đơn tại quầy không có vận chuyển");
        if (order.getStatus() == OrderStatus.CANCELLED) throw new BadRequestException("Đơn đã hủy không thể tạo vận đơn");
        OrderShipment shipment = repository.findByOrderId(orderId).orElseGet(() -> OrderShipment.builder()
                .order(order).shippingFee(request.shippingFee()).build());
        ShipmentStatus previous = shipment.getStatus();
        shipment.setCarrier(request.carrier().trim()); shipment.setTrackingCode(trim(request.trackingCode()));
        shipment.setStatus(request.status()); shipment.setShippingFee(request.shippingFee());
        shipment.setEstimatedDeliveryAt(request.estimatedDeliveryAt()); shipment.setNote(trim(request.note()));
        shipment.setUpdatedBy(userRepository.getReferenceById(actorId));
        if (request.status() == ShipmentStatus.PICKED_UP && shipment.getPickedUpAt() == null) shipment.setPickedUpAt(OffsetDateTime.now());
        if (request.status() == ShipmentStatus.DELIVERED && shipment.getDeliveredAt() == null) shipment.setDeliveredAt(OffsetDateTime.now());
        if ((request.status() == ShipmentStatus.PICKED_UP || request.status() == ShipmentStatus.IN_TRANSIT)
                && order.getStatus() == OrderStatus.PROCESSING) order.setStatus(OrderStatus.SHIPPING);
        if (request.status() == ShipmentStatus.DELIVERED && order.getStatus() == OrderStatus.SHIPPING) {
            order.setStatus(OrderStatus.COMPLETED);
            if (order.getPaymentMethod() == PaymentMethod.COD) order.setPaymentStatus(PaymentStatus.PAID);
        }
        orderRepository.save(order);
        if (previous != request.status()) notificationService.create(order.getUser(), "SHIPMENT_" + request.status().name(),
                "Cập nhật vận chuyển", "Đơn " + order.getOrderCode() + " đang ở trạng thái " + request.status(),
                "/orders/" + order.getId());
        return ShipmentResponse.from(repository.save(shipment));
    }
    private String trim(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
