package com.taphoa.shop.inventory.dto;

import com.taphoa.shop.inventory.InventoryMovement;
import com.taphoa.shop.inventory.InventoryMovementType;
import java.time.OffsetDateTime;

public record InventoryMovementResponse(
        Long id, Long productId, String productName, String sku,
        InventoryMovementType movementType, Integer quantityDelta,
        Integer stockBefore, Integer stockAfter, String referenceType,
        String referenceCode, String actorName, String reason, OffsetDateTime createdAt
) {
    public static InventoryMovementResponse from(InventoryMovement movement) {
        return new InventoryMovementResponse(
                movement.getId(), movement.getProduct().getId(), movement.getProduct().getName(),
                movement.getProduct().getSku(), movement.getMovementType(), movement.getQuantityDelta(),
                movement.getStockBefore(), movement.getStockAfter(), movement.getReferenceType(),
                movement.getReferenceCode(), movement.getActor() == null ? null : movement.getActor().getFullName(),
                movement.getReason(), movement.getCreatedAt());
    }
}
