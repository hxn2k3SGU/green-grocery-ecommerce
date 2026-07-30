package com.taphoa.shop.user;

/**
 * Nguồn gốc của tài khoản.
 *
 * <ul>
 *     <li>{@link #LOCAL}: người dùng tự đăng ký bằng email + mật khẩu.</li>
 *     <li>{@link #GOOGLE}: tài khoản được tạo qua đăng nhập Google, không có mật khẩu.</li>
 * </ul>
 */
public enum AuthProvider {
    LOCAL,
    GOOGLE
}
