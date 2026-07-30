package com.taphoa.shop.user;

/**
 * Vai trò của tài khoản. Quyền cụ thể của từng vai trò được khai báo tập trung
 * tại {@code SecurityConfig} — đọc ở đó là thấy toàn bộ bảng phân quyền.
 */
public enum Role {

    /** Khách hàng mua sắm trên website. */
    CUSTOMER,

    /** Nhân viên: bán hàng tại quầy, xem tồn kho, quản lý hoá đơn. */
    STAFF,

    /**
     * Quản lý: nhân sự và lương, thống kê doanh số/lợi nhuận, xem tồn kho,
     * nhà cung cấp, phiếu nhập hàng, sản phẩm.
     *
     * <p>Thay thế vai trò ADMIN cũ (migration V6 đã chuyển dữ liệu ADMIN sang MANAGER).
     */
    MANAGER;

    /** Tài khoản có được phép vào khu quản trị hay không. */
    public boolean isBackOffice() {
        return this == STAFF || this == MANAGER;
    }
}
