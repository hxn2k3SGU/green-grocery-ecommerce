package com.taphoa.shop.employee.dto;

import com.taphoa.shop.employee.SalaryPayment;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record SalaryPaymentResponse(
        Long id,
        Long employeeId,
        String employeeCode,
        String employeeName,
        String position,
        Integer periodMonth,
        Integer periodYear,
        BigDecimal baseSalary,
        BigDecimal bonus,
        BigDecimal deduction,
        BigDecimal netAmount,
        String status,
        OffsetDateTime paidAt,
        String note
) {
    public static SalaryPaymentResponse from(SalaryPayment salary) {
        return new SalaryPaymentResponse(
                salary.getId(),
                salary.getEmployee().getId(),
                salary.getEmployee().getEmployeeCode(),
                salary.getEmployee().getUser().getFullName(),
                salary.getEmployee().getPosition(),
                salary.getPeriodMonth(),
                salary.getPeriodYear(),
                salary.getBaseSalary(),
                salary.getBonus(),
                salary.getDeduction(),
                salary.getNetAmount(),
                salary.getStatus().name(),
                salary.getPaidAt(),
                salary.getNote()
        );
    }
}
