package com.taphoa.shop.chat;

import java.math.BigDecimal;
import java.util.List;

/**
 * Result of {@link ChatIntentParser#parse(String)}.
 * {@code leftoverWordIndices} points into {@code normalizedWords}/{@code originalWords}
 * for whatever tokens weren't consumed by price/sort/featured parsing — the
 * category matcher in {@link ChatService} further trims these down to a keyword.
 */
public record ParsedIntent(
        BigDecimal minPrice,
        BigDecimal maxPrice,
        String sort,
        boolean featured,
        List<Integer> leftoverWordIndices,
        String[] normalizedWords,
        String[] originalWords
) {
}
