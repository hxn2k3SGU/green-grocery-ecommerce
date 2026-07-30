package com.taphoa.shop.chat;

import com.taphoa.shop.common.TextNormalizer;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lightweight rule-based intent extraction for the shopping chat assistant.
 * No external AI service — parses price ranges, sort/featured intent and
 * leftover free-text keywords straight out of a Vietnamese chat message.
 */
@Component
public class ChatIntentParser {

    private static final Pattern AMOUNT_TOKEN =
            Pattern.compile("^(\\d+(?:[.,]\\d+)?)(k|nghin|ngan|tr|trieu|vnd|d)?$");

    private static final List<String[]> UNDER_PHRASES = List.of(
            new String[]{"duoi"}, new String[]{"nho", "hon"}, new String[]{"khong", "qua"},
            new String[]{"toi", "da"}, new String[]{"max"}
    );
    private static final List<String[]> OVER_PHRASES = List.of(
            new String[]{"tren"}, new String[]{"lon", "hon"}, new String[]{"toi", "thieu"},
            new String[]{"it", "nhat"}, new String[]{"min"}
    );
    private static final List<String[]> RANGE_CONNECTORS = List.of(
            new String[]{"den"}, new String[]{"toi"}, new String[]{"-"}
    );
    private static final List<String[]> CHEAP_SORT_PHRASES = List.of(
            new String[]{"re", "nhat"}, new String[]{"gia", "re"}, new String[]{"re"}
    );
    private static final List<String[]> EXPENSIVE_SORT_PHRASES = List.of(
            new String[]{"dat", "nhat"}, new String[]{"mac", "nhat"}, new String[]{"dat"}, new String[]{"mac"}
    );
    private static final List<String[]> FEATURED_PHRASES = List.of(
            new String[]{"noi", "bat"}, new String[]{"ban", "chay"}, new String[]{"hot"}, new String[]{"trending"}
    );

    private static final Set<String> STOPWORDS = Set.of(
            "cho", "toi", "minh", "ban", "san", "pham", "goi", "y", "tim", "kiem", "mua",
            "gia", "la", "cac", "nhung", "co", "khong", "voi", "va", "hay", "giup", "nay",
            "the", "nao", "gi", "mot", "vai", "chut", "xem", "nhe", "a", "oi", "up", "cai",
            "nhu", "de", "duoc", "shop", "hon", "nhat", "hong", "xin", "chao", "hi", "hello",
            "alo", "di", "vay", "ha", "he", "nhi", "ma", "roi", "dang", "muon", "biet", "ve"
    );

    public ParsedIntent parse(String rawMessage) {
        String trimmed = rawMessage == null ? "" : rawMessage.trim();
        String stripped = TextNormalizer.stripDiacritics(trimmed);

        String[] origWords = trimmed.isEmpty() ? new String[0] : trimmed.split("\\s+");
        String[] words = trimmed.isEmpty() ? new String[0] : stripped.split("\\s+");
        // clean trailing punctuation that isn't part of a number
        for (int i = 0; i < words.length; i++) {
            words[i] = words[i].replaceAll("[?!;:,.]+$", "");
        }

        boolean[] consumed = new boolean[words.length];
        BigDecimal minPrice = null;
        BigDecimal maxPrice = null;
        String sort = null;
        boolean featured = false;

        // 1) range: "tu <amount> (den|toi|-) <amount>"
        for (int i = 0; i < words.length; i++) {
            if (consumed[i] || !words[i].equals("tu")) continue;
            Integer amountIdx1 = nextAmountIndex(words, consumed, i + 1, i + 1);
            if (amountIdx1 == null) continue;
            int connectorIdx = amountIdx1 + 1;
            if (connectorIdx >= words.length || !isPhraseAt(words, connectorIdx, RANGE_CONNECTORS)) continue;
            int afterConnector = connectorIdx + 1;
            Integer amountIdx2 = nextAmountIndex(words, consumed, afterConnector, afterConnector);
            if (amountIdx2 == null) continue;

            BigDecimal a1 = parseAmount(words[amountIdx1]);
            BigDecimal a2 = parseAmount(words[amountIdx2]);
            if (a1 != null && a2 != null) {
                minPrice = a1.min(a2);
                maxPrice = a1.max(a2);
                consumed[i] = true;
                consumed[amountIdx1] = true;
                consumed[connectorIdx] = true;
                consumed[amountIdx2] = true;
            }
        }

        // 2) "duoi/nho hon/... <amount>" -> maxPrice
        maxPrice = applyComparator(words, consumed, UNDER_PHRASES, maxPrice, true);
        // 3) "tren/lon hon/... <amount>" -> minPrice
        minPrice = applyComparator(words, consumed, OVER_PHRASES, minPrice, false);

        // 4) sort / featured intent (phrases, anywhere in the message)
        for (int i = 0; i < words.length; i++) {
            if (consumed[i]) continue;
            int len;
            if (sort == null && (len = matchPhraseLengthAt(words, consumed, i, CHEAP_SORT_PHRASES)) > 0) {
                sort = "price_asc";
                for (int j = i; j < i + len; j++) consumed[j] = true;
            } else if (sort == null && (len = matchPhraseLengthAt(words, consumed, i, EXPENSIVE_SORT_PHRASES)) > 0) {
                sort = "price_desc";
                for (int j = i; j < i + len; j++) consumed[j] = true;
            } else if ((len = matchPhraseLengthAt(words, consumed, i, FEATURED_PHRASES)) > 0) {
                featured = true;
                for (int j = i; j < i + len; j++) consumed[j] = true;
            }
        }

        List<Integer> leftoverIdx = new ArrayList<>();
        for (int i = 0; i < words.length; i++) {
            if (!consumed[i] && !STOPWORDS.contains(words[i]) && !words[i].isBlank()) {
                leftoverIdx.add(i);
            }
        }

        return new ParsedIntent(minPrice, maxPrice, sort, featured, leftoverIdx, words, origWords);
    }

    private BigDecimal applyComparator(String[] words, boolean[] consumed, List<String[]> phrases, BigDecimal current, boolean isMax) {
        BigDecimal result = current;
        for (int i = 0; i < words.length; i++) {
            if (consumed[i]) continue;
            int phraseLen = matchPhraseLengthAt(words, consumed, i, phrases);
            if (phraseLen == 0) continue;
            Integer amountIdx = nextAmountIndex(words, consumed, i + phraseLen, i + phraseLen);
            if (amountIdx == null) continue;
            BigDecimal amount = parseAmount(words[amountIdx]);
            if (amount == null) continue;
            result = amount;
            for (int j = i; j < i + phraseLen; j++) consumed[j] = true;
            consumed[amountIdx] = true;
        }
        return result;
    }

    private int matchPhraseLengthAt(String[] words, boolean[] consumed, int idx, List<String[]> phrases) {
        for (String[] phrase : phrases) {
            if (idx + phrase.length > words.length) continue;
            boolean ok = true;
            for (int k = 0; k < phrase.length; k++) {
                if (consumed[idx + k] || !words[idx + k].equals(phrase[k])) {
                    ok = false;
                    break;
                }
            }
            if (ok) return phrase.length;
        }
        return 0;
    }

    private boolean isPhraseAt(String[] words, int idx, List<String[]> phrases) {
        for (String[] phrase : phrases) {
            if (idx + phrase.length > words.length) continue;
            boolean ok = true;
            for (int k = 0; k < phrase.length; k++) {
                if (!words[idx + k].equals(phrase[k])) {
                    ok = false;
                    break;
                }
            }
            if (ok) return true;
        }
        return false;
    }

    private Integer nextAmountIndex(String[] words, boolean[] consumed, int from, int to) {
        for (int i = from; i <= to && i < words.length; i++) {
            if (!consumed[i] && AMOUNT_TOKEN.matcher(words[i]).matches()) {
                return i;
            }
        }
        return null;
    }

    private BigDecimal parseAmount(String token) {
        Matcher m = AMOUNT_TOKEN.matcher(token);
        if (!m.matches()) return null;

        String numberPart = m.group(1);
        String unit = m.group(2);

        BigDecimal number;
        try {
            if (unit == null || unit.equals("d") || unit.equals("vnd")) {
                // no unit / plain đồng: dot or comma is a thousands separator (e.g. 200.000)
                number = new BigDecimal(numberPart.replace(".", "").replace(",", ""));
            } else {
                // k/nghin/ngan/tr/trieu: dot or comma is a decimal separator (e.g. 1.5tr)
                number = new BigDecimal(numberPart.replace(",", "."));
            }
        } catch (NumberFormatException e) {
            return null;
        }

        return switch (unit == null ? "" : unit) {
            case "k", "nghin", "ngan" -> number.multiply(BigDecimal.valueOf(1_000));
            case "tr", "trieu" -> number.multiply(BigDecimal.valueOf(1_000_000));
            default -> number;
        };
    }
}
