package com.taphoa.shop.inventory;

import com.taphoa.shop.inventory.dto.StocktakeRequest;
import com.taphoa.shop.product.*;
import com.taphoa.shop.user.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class StocktakeServiceTests {
    @Test
    void completingDraftAppliesCountedQuantityExactlyOnce() {
        StocktakeRepository stocktakes = mock(StocktakeRepository.class);
        ProductRepository products = mock(ProductRepository.class);
        UserRepository users = mock(UserRepository.class);
        InventoryMovementService movements = mock(InventoryMovementService.class);
        StocktakeService service = new StocktakeService(stocktakes, products, users, movements);
        Product product = Product.builder().id(9L).name("Gạo").stockQuantity(10).build();
        User manager = User.builder().id(3L).fullName("Quản lý").build();
        Stocktake stocktake = Stocktake.builder().id(7L).code("KK001").build();
        stocktake.addItem(StocktakeItem.builder().product(product).expectedQuantity(10).countedQuantity(8).build());
        when(stocktakes.findByIdForUpdate(7L)).thenReturn(Optional.of(stocktake));
        when(products.findAllByIdForUpdate(List.of(9L))).thenReturn(List.of(product));
        when(users.getReferenceById(3L)).thenReturn(manager);
        when(stocktakes.save(stocktake)).thenReturn(stocktake);

        var response = service.complete(7L, 3L);

        assertThat(product.getStockQuantity()).isEqualTo(8);
        assertThat(response.status()).isEqualTo(StocktakeStatus.COMPLETED);
        verify(movements).record(product, InventoryMovementType.STOCKTAKE, 10, 8,
                "STOCKTAKE", "KK001", manager, "Chốt phiếu kiểm kê KK001");
    }
}
