package com.taphoa.shop.inventory.dto;

import jakarta.validation.constraints.*;

public record InventoryAdjustmentRequest(
        @NotNull @Min(0) Integer newQuantity,
        @NotBlank @Size(max = 500) String reason
) {}
