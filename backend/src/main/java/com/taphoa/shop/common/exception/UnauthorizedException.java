package com.taphoa.shop.common.exception;

/**
 * Thông tin xác thực không hợp lệ hoặc đã hết hạn (HTTP 401).
 * Ví dụ: Google ID token sai chữ ký, sai audience hoặc hết hạn.
 */
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String message) {
        super(message);
    }
}
