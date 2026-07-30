package com.taphoa.shop.employee.dto;

import com.taphoa.shop.employee.Employee;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record EmployeeResponse(
        Long id,
        String employeeCode,
        Long userId,
        String fullName,
        String email,
        String phone,
        String role,
        String position,
        BigDecimal baseSalary,
        LocalDate hiredAt,
        String status,
        String note,
        OffsetDateTime createdAt
) {
    public static EmployeeResponse from(Employee employee) {
        return new EmployeeResponse(
                employee.getId(),
                employee.getEmployeeCode(),
                employee.getUser().getId(),
                employee.getUser().getFullName(),
                employee.getUser().getEmail(),
                employee.getUser().getPhone(),
                employee.getUser().getRole().name(),
                employee.getPosition(),
                employee.getBaseSalary(),
                employee.getHiredAt(),
                employee.getStatus().name(),
                employee.getNote(),
                employee.getCreatedAt()
        );
    }
}
