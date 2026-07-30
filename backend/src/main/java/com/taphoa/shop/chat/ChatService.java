package com.taphoa.shop.chat;

import com.taphoa.shop.category.Category;
import com.taphoa.shop.category.CategoryRepository;
import com.taphoa.shop.chat.dto.ChatResponse;
import com.taphoa.shop.common.PageResponse;
import com.taphoa.shop.common.TextNormalizer;
import com.taphoa.shop.product.ProductService;
import com.taphoa.shop.product.dto.ProductSummaryResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ChatService {

    private static final int CHAT_RESULT_SIZE = 6;
    private static final Locale VN = Locale.of("vi", "VN");

    private final ChatIntentParser intentParser;
    private final CategoryRepository categoryRepository;
    private final ProductService productService;

    @Transactional(readOnly = true)
    public ChatResponse handle(String message) {
        ParsedIntent intent = intentParser.parse(message);

        List<Category> categories = categoryRepository.findAll();
        CategoryMatch categoryMatch = matchCategory(intent, categories);
        String keyword = buildKeyword(intent, categoryMatch.matchedIndices());

        boolean hasAnyIntent = intent.minPrice() != null || intent.maxPrice() != null
                || categoryMatch.category() != null || (keyword != null && !keyword.isBlank())
                || intent.featured() || intent.sort() != null;

        if (!hasAnyIntent) {
            return new ChatResponse(
                    "Chào bạn! Mình là trợ lý mua sắm của Tạp Hóa Xanh 🛒. "
                            + "Bạn thử hỏi mình kiểu như “gợi ý đồ uống dưới 50k”, “bánh kẹo giá rẻ” hoặc “tìm nước mắm” xem sao nhé!",
                    List.of(), 0, null
            );
        }

        String categorySlug = categoryMatch.category() != null ? categoryMatch.category().getSlug() : null;

        PageResponse<ProductSummaryResponse> result = productService.search(
                categorySlug, intent.minPrice(), intent.maxPrice(), keyword,
                intent.featured() ? Boolean.TRUE : null, intent.sort(), 0, CHAT_RESULT_SIZE
        );

        String reply = buildReply(intent, categoryMatch.category(), keyword, result.totalItems());
        String viewAllQuery = result.totalItems() > 0
                ? buildViewAllQuery(categorySlug, intent.minPrice(), intent.maxPrice(), keyword, intent.sort(), intent.featured())
                : null;

        return new ChatResponse(reply, result.items(), result.totalItems(), viewAllQuery);
    }

    private record CategoryMatch(Category category, Set<Integer> matchedIndices) {
    }

    private CategoryMatch matchCategory(ParsedIntent intent, List<Category> categories) {
        Category best = null;
        Set<Integer> bestIndices = Set.of();

        for (Category category : categories) {
            Set<String> vocab = buildVocab(category);
            Set<Integer> matched = new HashSet<>();
            for (Integer idx : intent.leftoverWordIndices()) {
                if (vocab.contains(intent.normalizedWords()[idx])) {
                    matched.add(idx);
                }
            }
            if (matched.size() > bestIndices.size()) {
                best = category;
                bestIndices = matched;
            }
        }

        return new CategoryMatch(best, bestIndices);
    }

    private Set<String> buildVocab(Category category) {
        String text = category.getName() + " " + (category.getDescription() != null ? category.getDescription() : "");
        String normalized = TextNormalizer.stripDiacritics(text);
        return Arrays.stream(normalized.split("[^a-z0-9]+"))
                .filter(w -> w.length() > 1)
                .collect(Collectors.toSet());
    }

    private String buildKeyword(ParsedIntent intent, Set<Integer> categoryMatchedIndices) {
        List<String> keywordParts = new ArrayList<>();
        for (Integer idx : intent.leftoverWordIndices()) {
            if (!categoryMatchedIndices.contains(idx)) {
                keywordParts.add(intent.originalWords()[idx]);
            }
        }
        String keyword = String.join(" ", keywordParts).trim();
        return keyword.isBlank() ? null : keyword;
    }

    private String buildReply(ParsedIntent intent, Category category, String keyword, long totalMatches) {
        StringBuilder clause = new StringBuilder();
        if (category != null) {
            clause.append(" trong danh mục \"").append(category.getName()).append("\"");
        }
        if (keyword != null) {
            clause.append(" liên quan đến \"").append(keyword).append("\"");
        }
        if (intent.minPrice() != null && intent.maxPrice() != null) {
            clause.append(" giá từ ").append(formatVnd(intent.minPrice())).append(" đến ").append(formatVnd(intent.maxPrice()));
        } else if (intent.maxPrice() != null) {
            clause.append(" giá dưới ").append(formatVnd(intent.maxPrice()));
        } else if (intent.minPrice() != null) {
            clause.append(" giá trên ").append(formatVnd(intent.minPrice()));
        }

        if (totalMatches == 0) {
            return "Mình chưa tìm thấy sản phẩm nào" + clause + ". Bạn thử đổi từ khóa hoặc khoảng giá xem sao nhé!";
        }

        return "Mình tìm được " + totalMatches + " sản phẩm" + clause + ". Đây là gợi ý cho bạn:";
    }

    private String formatVnd(BigDecimal amount) {
        return NumberFormat.getNumberInstance(VN).format(amount) + "đ";
    }

    private String buildViewAllQuery(String categorySlug, BigDecimal minPrice, BigDecimal maxPrice, String keyword, String sort, boolean featured) {
        UriComponentsBuilder builder = UriComponentsBuilder.newInstance();
        if (categorySlug != null) builder.queryParam("category", categorySlug);
        if (minPrice != null) builder.queryParam("minPrice", minPrice.toBigInteger());
        if (maxPrice != null) builder.queryParam("maxPrice", maxPrice.toBigInteger());
        if (keyword != null) builder.queryParam("q", keyword);
        if (sort != null) builder.queryParam("sort", sort);
        if (featured) builder.queryParam("featured", "true");
        String query = builder.build().getQuery();
        return query == null ? "" : query;
    }
}
