package com.taphoa.shop.chat.dto;

import com.taphoa.shop.product.dto.ProductSummaryResponse;

import java.util.List;

public record ChatResponse(
        String reply,
        List<ProductSummaryResponse> products,
        long totalMatches,
        String viewAllQuery
) {
}
