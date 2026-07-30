package com.taphoa.shop.purchase;

public enum PurchaseStatus {
    /** Đang soạn — chưa cộng vào kho, còn sửa và xoá được. */
    DRAFT,
    /** Đã nhận hàng — đã cộng tồn kho và cập nhật giá vốn, khoá không cho sửa. */
    RECEIVED,
    /** Huỷ khi chưa nhận hàng. */
    CANCELLED
}
