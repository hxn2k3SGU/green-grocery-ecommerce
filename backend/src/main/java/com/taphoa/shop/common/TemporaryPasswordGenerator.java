package com.taphoa.shop.common;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * Sinh mật khẩu tạm cho luồng "Quên mật khẩu".
 *
 * <p>Dùng {@link SecureRandom} (KHÔNG dùng {@code java.util.Random} hay {@code Math.random}
 * vì chúng có thể đoán trước được). Bộ ký tự đã loại bỏ các ký tự dễ nhìn nhầm khi
 * người dùng chép mật khẩu từ email: {@code 0 O o 1 l I}.
 */
@Component
public class TemporaryPasswordGenerator {

    /** Chữ hoa, đã bỏ I và O. */
    private static final String UPPERCASE = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    /** Chữ thường, đã bỏ l và o. */
    private static final String LOWERCASE = "abcdefghijkmnpqrstuvwxyz";
    /** Chữ số, đã bỏ 0 và 1. */
    private static final String DIGITS = "23456789";
    private static final String ALL = UPPERCASE + LOWERCASE + DIGITS;

    public static final int LENGTH = 10;

    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * @return mật khẩu dài đúng {@value #LENGTH} ký tự, chắc chắn có ít nhất
     * một chữ hoa, một chữ thường và một chữ số, vị trí các loại được xáo trộn ngẫu nhiên.
     */
    public String generate() {
        char[] password = new char[LENGTH];

        // Bảo đảm đủ 3 loại ký tự.
        password[0] = pick(UPPERCASE);
        password[1] = pick(LOWERCASE);
        password[2] = pick(DIGITS);

        for (int i = 3; i < LENGTH; i++) {
            password[i] = pick(ALL);
        }

        shuffle(password);
        return new String(password);
    }

    private char pick(String alphabet) {
        return alphabet.charAt(secureRandom.nextInt(alphabet.length()));
    }

    /** Fisher-Yates để 3 ký tự bắt buộc không luôn nằm ở đầu chuỗi. */
    private void shuffle(char[] chars) {
        for (int i = chars.length - 1; i > 0; i--) {
            int j = secureRandom.nextInt(i + 1);
            char tmp = chars[i];
            chars[i] = chars[j];
            chars[j] = tmp;
        }
    }
}
