package com.taphoa.shop.supplier.dto;

import com.taphoa.shop.supplier.Supplier;

import java.time.OffsetDateTime;

public record SupplierResponse(
        Long id,
        String name,
        String contactPerson,
        String phone,
        String email,
        String address,
        String taxCode,
        String note,
        Boolean isActive,
        OffsetDateTime createdAt
) {
    public static SupplierResponse from(Supplier supplier) {
        return new SupplierResponse(
                supplier.getId(),
                supplier.getName(),
                supplier.getContactPerson(),
                supplier.getPhone(),
                supplier.getEmail(),
                supplier.getAddress(),
                supplier.getTaxCode(),
                supplier.getNote(),
                supplier.getIsActive(),
                supplier.getCreatedAt()
        );
    }
}
