package com.taphoa.shop.employee.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Dữ liệu tạo/sửa một nhân viên. Khi TẠO, hệ thống đồng thời mở tài khoản đăng
 * nhập cho người này — nên có cả email và mật khẩu khởi tạo.
 */
public record EmployeeRequest(
        @NotBlank(message = "Họ tên không được để trống")
        @Size(max = 150, message = "Họ tên tối đa 150 ký tự")
        String fullName,

        @NotBlank(message = "Email không được để trống")
        @Email(message = "Email không hợp lệ")
        @Size(max = 150, message = "Email tối đa 150 ký tự")
        String email,

        /** Chỉ dùng khi tạo mới. Sửa nhân viên thì bỏ trống để giữ nguyên mật khẩu cũ. */
        @Size(min = 8, max = 72, message = "Mật khẩu phải từ 8 đến 72 ký tự")
        String password,

        @Pattern(regexp = "^$|^0\\d{9,10}$", message = "Số điện thoại phải gồm 10-11 số và bắt đầu bằng 0")
        String phone,

        @NotBlank(message = "Vui lòng chọn vai trò")
        @Pattern(regexp = "STAFF|MANAGER", message = "Vai trò chỉ có thể là STAFF hoặc MANAGER")
        String role,

        @NotBlank(message = "Chức vụ không được để trống")
        @Size(max = 100, message = "Chức vụ tối đa 100 ký tự")
        String position,

        @NotNull(message = "Lương cơ bản không được để trống")
        @DecimalMin(value = "0", message = "Lương cơ bản không được âm")
        @Digits(integer = 10, fraction = 2, message = "Lương cơ bản không hợp lệ")
        BigDecimal baseSalary,

        LocalDate hiredAt,

        @Pattern(regexp = "ACTIVE|INACTIVE", message = "Trạng thái chỉ có thể là ACTIVE hoặc INACTIVE")
        String status,

        @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
        String note
) {
}
