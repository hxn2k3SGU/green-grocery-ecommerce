package com.taphoa.shop.payment;

import com.taphoa.shop.common.exception.BadRequestException;
import com.taphoa.shop.order.Order;
import com.taphoa.shop.order.OrderChannel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.TreeMap;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.ZoneId;
import java.util.LinkedHashMap;

@Service
public class VnpayService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final String HMAC_ALGORITHM = "HmacSHA512";

    private final String tmnCode;
    private final String hashSecret;
    private final String payUrl;
    private final String returnUrl;
    private final String posReturnUrl;

    @Value("${app.vnpay.refund-url:https://sandbox.vnpayment.vn/merchant_webapi/api/transaction}")
    private String refundUrl;

    public VnpayService(
            @Value("${app.vnpay.tmn-code}") String tmnCode,
            @Value("${app.vnpay.hash-secret}") String hashSecret,
            @Value("${app.vnpay.pay-url}") String payUrl,
            @Value("${app.vnpay.return-url}") String returnUrl,
            @Value("${app.vnpay.pos-return-url}") String posReturnUrl
    ) {
        this.tmnCode = tmnCode;
        this.hashSecret = hashSecret;
        this.payUrl = payUrl;
        this.returnUrl = returnUrl;
        this.posReturnUrl = posReturnUrl;
    }

    public void requireConfigured() {
        if (isBlank(tmnCode) || isBlank(hashSecret) || isBlank(payUrl)) {
            throw new BadRequestException(
                    "VNPay chưa được cấu hình. Vui lòng đặt TAPHOA_VNPAY_TMN_CODE và TAPHOA_VNPAY_HASH_SECRET."
            );
        }
    }

    public String buildPaymentUrl(Order order, String ipAddress) {
        requireConfigured();
        OffsetDateTime now = OffsetDateTime.now();
        String selectedReturnUrl = order.getChannel() == OrderChannel.POS ? posReturnUrl : returnUrl;
        if (isBlank(selectedReturnUrl)) {
            throw new BadRequestException("Chưa cấu hình địa chỉ trả về từ VNPay");
        }

        TreeMap<String, String> params = new TreeMap<>();
        params.put("vnp_Version", "2.1.0");
        params.put("vnp_Command", "pay");
        params.put("vnp_TmnCode", tmnCode);
        params.put("vnp_Amount", order.getTotal().multiply(java.math.BigDecimal.valueOf(100)).setScale(0, java.math.RoundingMode.HALF_UP).toString());
        params.put("vnp_CurrCode", "VND");
        params.put("vnp_TxnRef", order.getOrderCode());
        params.put("vnp_OrderInfo", "Thanh toan don hang " + order.getOrderCode());
        params.put("vnp_OrderType", "other");
        params.put("vnp_Locale", "vn");
        params.put("vnp_ReturnUrl", selectedReturnUrl);
        params.put("vnp_IpAddr", ipAddress);
        params.put("vnp_CreateDate", now.format(DATE_FORMAT));
        params.put("vnp_ExpireDate", now.plusMinutes(15).format(DATE_FORMAT));

        String query = buildEncodedQuery(params);
        String secureHash = hmacSHA512(hashSecret, query);

        return payUrl + "?" + query + "&vnp_SecureHash=" + secureHash;
    }

    public boolean isValidSignature(Map<String, String> params) {
        String receivedHash = params.get("vnp_SecureHash");
        if (receivedHash == null) {
            return false;
        }

        TreeMap<String, String> filtered = new TreeMap<>();
        for (Map.Entry<String, String> entry : params.entrySet()) {
            String key = entry.getKey();
            if (!key.equals("vnp_SecureHash") && !key.equals("vnp_SecureHashType") && entry.getValue() != null && !entry.getValue().isEmpty()) {
                filtered.put(key, entry.getValue());
            }
        }

        String query = buildEncodedQuery(filtered);
        String computedHash = hmacSHA512(hashSecret, query);
        return computedHash.equalsIgnoreCase(receivedHash);
    }

    public RefundGatewayResult refund(Order order, PaymentTransaction payment, java.math.BigDecimal refundAmount, String requestId,
                                      String ipAddress, String createdBy) {
        requireConfigured();
        if (isBlank(refundUrl)) throw new BadRequestException("Chưa cấu hình API hoàn tiền VNPay");
        OffsetDateTime now = OffsetDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        String amount = refundAmount.multiply(java.math.BigDecimal.valueOf(100))
                .setScale(0, java.math.RoundingMode.HALF_UP).toString();
        String transactionType = refundAmount.compareTo(order.getTotal()) >= 0 ? "02" : "03";
        String transactionDate = payment.getPaidAt() == null
                ? order.getCreatedAt().format(DATE_FORMAT) : payment.getPaidAt().format(DATE_FORMAT);
        String orderInfo = "Hoan tien don hang " + order.getOrderCode();
        String transactionNo = payment.getGatewayTransactionNo();
        String createDate = now.format(DATE_FORMAT);
        String hashData = String.join("|", requestId, "2.1.0", "refund", tmnCode, transactionType,
                order.getOrderCode(), amount, transactionNo, transactionDate, createdBy, createDate,
                ipAddress, orderInfo);

        Map<String, String> body = new LinkedHashMap<>();
        body.put("vnp_RequestId", requestId);
        body.put("vnp_Version", "2.1.0");
        body.put("vnp_Command", "refund");
        body.put("vnp_TmnCode", tmnCode);
        body.put("vnp_TransactionType", transactionType);
        body.put("vnp_TxnRef", order.getOrderCode());
        body.put("vnp_Amount", amount);
        body.put("vnp_TransactionNo", transactionNo);
        body.put("vnp_TransactionDate", transactionDate);
        body.put("vnp_CreateBy", createdBy);
        body.put("vnp_CreateDate", createDate);
        body.put("vnp_IpAddr", ipAddress);
        body.put("vnp_OrderInfo", orderInfo);
        body.put("vnp_SecureHash", hmacSHA512(hashSecret, hashData));
        try {
            String json = new ObjectMapper().writeValueAsString(body);
            HttpRequest request = HttpRequest.newBuilder(URI.create(refundUrl))
                    .header("Content-Type", "application/json")
                    .timeout(java.time.Duration.ofSeconds(15))
                    .POST(HttpRequest.BodyPublishers.ofString(json)).build();
            HttpResponse<String> response = HttpClient.newHttpClient()
                    .send(request, HttpResponse.BodyHandlers.ofString());
            @SuppressWarnings("unchecked")
            Map<String, Object> result = new ObjectMapper().readValue(response.body(), Map.class);
            String code = String.valueOf(result.getOrDefault("vnp_ResponseCode", "99"));
            String message = String.valueOf(result.getOrDefault("vnp_Message", "VNPay không trả về thông báo"));
            return new RefundGatewayResult("00".equals(code), code, message);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new BadRequestException("Yêu cầu hoàn tiền VNPay bị gián đoạn");
        } catch (Exception ex) {
            throw new BadRequestException("Không thể kết nối API hoàn tiền VNPay: " + ex.getMessage());
        }
    }

    public record RefundGatewayResult(boolean success, String responseCode, String message) {}

    private String buildEncodedQuery(TreeMap<String, String> params) {
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (Map.Entry<String, String> entry : params.entrySet()) {
            if (!first) {
                sb.append('&');
            }
            sb.append(URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8));
            sb.append('=');
            sb.append(URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8));
            first = false;
        }
        return sb.toString();
    }

    private String hmacSHA512(String key, String data) {
        try {
            Mac hmac = Mac.getInstance(HMAC_ALGORITHM);
            hmac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));
            byte[] bytes = hmac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : bytes) {
                String h = Integer.toHexString(0xff & b);
                if (h.length() == 1) {
                    hex.append('0');
                }
                hex.append(h);
            }
            return hex.toString();
        } catch (Exception e) {
            throw new IllegalStateException("Không thể tạo chữ ký VNPay", e);
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
