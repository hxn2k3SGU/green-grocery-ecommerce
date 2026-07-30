package com.taphoa.shop.supplier.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SupplierRequest(
        @NotBlank(message = "Tên nhà cung cấp không được để trống")
        @Size(max = 200, message = "Tên nhà cung cấp tối đa 200 ký tự")
        String name,

        @Size(max = 150, message = "Tên người liên hệ tối đa 150 ký tự")
        String contactPerson,

        @Pattern(regexp = "^$|^0\\d{9,10}$", message = "Số điện thoại phải gồm 10-11 số và bắt đầu bằng 0")
        String phone,

        @Email(message = "Email không hợp lệ")
        @Size(max = 150, message = "Email tối đa 150 ký tự")
        String email,

        @Size(max = 500, message = "Địa chỉ tối đa 500 ký tự")
        String address,

        @Size(max = 50, message = "Mã số thuế tối đa 50 ký tự")
        String taxCode,

        @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
        String note,

        Boolean isActive
) {
}
