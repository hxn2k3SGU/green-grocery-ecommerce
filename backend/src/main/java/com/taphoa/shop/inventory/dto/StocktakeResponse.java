package com.taphoa.shop.inventory.dto;

import com.taphoa.shop.inventory.*;
import java.time.OffsetDateTime;
import java.util.List;

public record StocktakeResponse(Long id, String code, StocktakeStatus status, String note, String createdBy,
        String completedBy, OffsetDateTime createdAt, OffsetDateTime completedAt, List<Item> items) {
    public record Item(Long productId, String productName, String sku, Integer expectedQuantity,
                       Integer countedQuantity, Integer variance) {}
    public static StocktakeResponse from(Stocktake value) {
        return new StocktakeResponse(value.getId(), value.getCode(), value.getStatus(), value.getNote(),
                value.getCreatedBy() == null ? null : value.getCreatedBy().getFullName(),
                value.getCompletedBy() == null ? null : value.getCompletedBy().getFullName(), value.getCreatedAt(),
                value.getCompletedAt(), value.getItems().stream().map(i -> new Item(i.getProduct().getId(),
                i.getProduct().getName(), i.getProduct().getSku(), i.getExpectedQuantity(), i.getCountedQuantity(),
                i.getCountedQuantity() - i.getExpectedQuantity())).toList());
    }
}
