package com.taphoa.shop.common;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

public final class SlugUtils {

    private static final Pattern NON_LATIN = Pattern.compile("[^a-z0-9]+");
    private static final Pattern EDGES_DASHES = Pattern.compile("(^-+)|(-+$)");

    private SlugUtils() {
    }

    public static String toSlug(String input) {
        String normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .replace('đ', 'd')
                .replace('Đ', 'D')
                .toLowerCase(Locale.ROOT);

        String slug = NON_LATIN.matcher(normalized).replaceAll("-");
        return EDGES_DASHES.matcher(slug).replaceAll("");
    }
}
