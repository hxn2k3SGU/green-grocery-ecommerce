package com.taphoa.shop.common.exception;

/**
 * Yêu cầu hợp lệ về mặt cú pháp nhưng xung đột với dữ liệu hiện có (HTTP 409).
 * Ví dụ: đăng nhập Google bằng email đã được đăng ký bằng mật khẩu.
 */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
