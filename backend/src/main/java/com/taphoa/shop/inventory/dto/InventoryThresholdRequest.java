package com.taphoa.shop.inventory.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record InventoryThresholdRequest(@NotNull @Min(0) Integer minStockQuantity) {}
