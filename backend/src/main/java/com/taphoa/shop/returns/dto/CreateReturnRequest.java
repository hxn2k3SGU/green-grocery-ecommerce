package com.taphoa.shop.returns.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public record CreateReturnRequest(
        @NotBlank @Size(max = 500) String reason,
        @Size(max = 500) String note,
        @NotEmpty List<@Valid Item> items) {
    public record Item(@NotNull Long orderItemId, @NotNull @Min(1) Integer quantity) {}
}
