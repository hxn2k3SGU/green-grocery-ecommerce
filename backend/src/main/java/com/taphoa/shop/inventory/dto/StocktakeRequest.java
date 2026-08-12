package com.taphoa.shop.inventory.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public record StocktakeRequest(@Size(max = 500) String note, @NotEmpty List<@Valid Item> items) {
    public record Item(@NotNull Long productId, @NotNull @Min(0) Integer countedQuantity) {}
}
