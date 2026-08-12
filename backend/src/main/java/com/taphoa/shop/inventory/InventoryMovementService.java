package com.taphoa.shop.inventory;

import com.taphoa.shop.product.Product;
import com.taphoa.shop.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class InventoryMovementService {
    private final InventoryMovementRepository repository;

    public void record(Product product, InventoryMovementType type, int before, int after,
                       String referenceType, String referenceCode, User actor, String reason) {
        int delta = after - before;
        if (delta == 0) return;
        repository.save(InventoryMovement.builder()
                .product(product).movementType(type).quantityDelta(delta)
                .stockBefore(before).stockAfter(after)
                .referenceType(referenceType).referenceCode(referenceCode)
                .actor(actor).reason(reason).build());
    }
}
