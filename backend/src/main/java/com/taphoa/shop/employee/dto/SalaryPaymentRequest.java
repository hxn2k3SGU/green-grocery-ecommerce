package com.taphoa.shop.employee.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record SalaryPaymentRequest(
        @NotNull(message = "Vui lòng chọn nhân viên")
        Long employeeId,

        @NotNull(message = "Vui lòng chọn tháng")
        @Min(value = 1, message = "Tháng phải từ 1 đến 12")
        @Max(value = 12, message = "Tháng phải từ 1 đến 12")
        Integer periodMonth,

        @NotNull(message = "Vui lòng chọn năm")
        @Min(value = 2000, message = "Năm không hợp lệ")
        @Max(value = 2100, message = "Năm không hợp lệ")
        Integer periodYear,

        @DecimalMin(value = "0", message = "Thưởng không được âm")
        @Digits(integer = 10, fraction = 2, message = "Thưởng không hợp lệ")
        BigDecimal bonus,

        @DecimalMin(value = "0", message = "Khấu trừ không được âm")
        @Digits(integer = 10, fraction = 2, message = "Khấu trừ không hợp lệ")
        BigDecimal deduction,

        @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
        String note
) {
}
