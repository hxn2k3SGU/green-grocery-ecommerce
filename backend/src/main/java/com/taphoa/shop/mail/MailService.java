package com.taphoa.shop.mail;

import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;

/**
 * Gửi email giao dịch (HTML, tiếng Việt có dấu) qua SMTP.
 *
 * <p>Mọi phương thức gửi đều chạy bất đồng bộ ({@code @Async("mailExecutor")}) VÀ bọc
 * try/catch: SMTP chậm hoặc lỗi sẽ không bao giờ làm API trả 500 hay treo request.
 *
 * <p>Khi {@code app.mail.enabled=false} thì chỉ ghi log ra console — tiện cho môi trường
 * dev chưa cấu hình App Password của Gmail.
 */
@Service
@Slf4j
public class MailService {

    /** Tên hiển thị trong email — giữ trùng với tên cửa hàng trên web. */
    private static final String BRAND = "Tạp Hóa Xanh";

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final boolean enabled;
    private final boolean printTempPasswordToConsole;
    private final String from;
    private final String fromName;

    public MailService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${app.mail.enabled:false}") boolean enabled,
            @Value("${app.mail.print-temp-password-to-console:false}") boolean printTempPasswordToConsole,
            @Value("${app.mail.from:}") String from,
            @Value("${app.mail.from-name:" + BRAND + "}") String fromName,
            @Value("${spring.mail.username:}") String smtpUsername
    ) {
        this.mailSenderProvider = mailSenderProvider;
        this.enabled = enabled;
        this.printTempPasswordToConsole = printTempPasswordToConsole;
        // Không cấu hình app.mail.from thì dùng luôn tài khoản SMTP làm người gửi.
        this.from = StringUtils.hasText(from) ? from.trim() : smtpUsername.trim();
        this.fromName = StringUtils.hasText(fromName) ? fromName.trim() : BRAND;
    }

    /** Email (a): gửi mật khẩu tạm cho tài khoản đăng ký bằng mật khẩu. */
    public void sendTemporaryPassword(String toEmail, String fullName, String temporaryPassword, int ttlMinutes) {
        if (!enabled) {
            if (printTempPasswordToConsole) {
                log.warn("""

                        [CHẾ ĐỘ DEV — KHÔNG DÙNG TRÊN MÁY THẬT]
                        Mật khẩu tạm của {} là: {}
                        Đang in ra console vì app.mail.print-temp-password-to-console=true.""",
                        toEmail, temporaryPassword);
            } else {
                log.info("[MAIL TẮT] Đã sinh mật khẩu tạm cho {} nhưng không gửi email. "
                        + "Đặt TAPHOA_MAIL_ENABLED=true để gửi thật, hoặc "
                        + "TAPHOA_MAIL_PRINT_TEMP_PASSWORD=true để in ra console khi dev.", toEmail);
            }
            return;
        }
        send(toEmail,
                "Mật khẩu tạm đăng nhập " + BRAND,
                buildTemporaryPasswordHtml(fullName, temporaryPassword, ttlMinutes));
    }

    /** Email (b): nhắc người dùng rằng tài khoản này đăng nhập bằng Google. */
    public void sendGoogleAccountReminder(String toEmail, String fullName) {
        if (!enabled) {
            log.info("[MAIL TẮT] Nhắc tài khoản Google cho {}", toEmail);
            return;
        }
        send(toEmail,
                "Tài khoản " + BRAND + " của bạn đăng nhập bằng Google",
                buildGoogleReminderHtml(fullName));
    }

    private void send(String toEmail, String subject, String html) {
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null) {
            log.warn("Chưa cấu hình JavaMailSender (spring.mail.host), bỏ qua email gửi tới {}", toEmail);
            return;
        }
        if (!StringUtils.hasText(from)) {
            log.warn("Chưa cấu hình TAPHOA_MAIL_FROM / TAPHOA_MAIL_USERNAME, bỏ qua email gửi tới {}", toEmail);
            return;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper =
                    new MimeMessageHelper(message, false, StandardCharsets.UTF_8.name());
            helper.setFrom(from, fromName);
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(html, true);
            mailSender.send(message);
            log.info("Đã gửi email \"{}\" tới {}", subject, toEmail);
        } catch (Exception ex) {
            // Nuốt lỗi có chủ đích: lỗi SMTP không được ảnh hưởng tới phản hồi API.
            log.error("Không gửi được email \"{}\" tới {}: {}", subject, toEmail, ex.getMessage(), ex);
        }
    }

    // ------------------------------------------------------------------
    // Nội dung email
    // ------------------------------------------------------------------

    private String buildTemporaryPasswordHtml(String fullName, String temporaryPassword, int ttlMinutes) {
        return wrap("Mật khẩu tạm của bạn", """
                <p style="margin:0 0 16px">Xin chào <strong>%s</strong>,</p>
                <p style="margin:0 0 16px">
                  Chúng tôi nhận được yêu cầu khôi phục mật khẩu cho tài khoản
                  <strong>%s</strong> của bạn. Dưới đây là mật khẩu tạm thời:
                </p>
                <div style="margin:24px 0;padding:20px;border-radius:12px;background:#f8fafc;
                            border:1px dashed #cbd5e1;text-align:center">
                  <div style="font-size:13px;color:#64748b;margin-bottom:8px">Mật khẩu tạm</div>
                  <div style="font-family:'Courier New',Consolas,monospace;font-size:30px;
                              font-weight:700;letter-spacing:5px;color:#0f172a">%s</div>
                  <div style="font-size:13px;color:#b45309;margin-top:10px">
                    Hết hạn sau %d phút
                  </div>
                </div>
                <div style="margin:0 0 16px;padding:14px 16px;border-radius:10px;
                            background:#fffbeb;border-left:4px solid #f59e0b;color:#78350f">
                  <strong>Lưu ý quan trọng:</strong> ngay sau khi bạn đăng nhập bằng mật khẩu tạm này,
                  hệ thống sẽ yêu cầu bạn đặt mật khẩu mới. Trước khi đặt xong, bạn sẽ không dùng
                  được các chức năng khác.
                </div>
                <div style="margin:0 0 16px;padding:14px 16px;border-radius:10px;
                            background:#f0fdf4;border-left:4px solid #22c55e;color:#14532d">
                  <strong>Bạn không yêu cầu việc này?</strong> Cứ bỏ qua email —
                  <strong>mật khẩu cũ của bạn vẫn dùng bình thường</strong> và tài khoản không hề
                  bị ảnh hưởng. Mật khẩu tạm ở trên sẽ tự hết hạn sau %d phút.
                </div>
                """.formatted(escape(displayName(fullName)), BRAND, escape(temporaryPassword),
                        ttlMinutes, ttlMinutes));
    }

    private String buildGoogleReminderHtml(String fullName) {
        return wrap("Tài khoản của bạn đăng nhập bằng Google", """
                <p style="margin:0 0 16px">Xin chào <strong>%s</strong>,</p>
                <p style="margin:0 0 16px">
                  Chúng tôi nhận được yêu cầu khôi phục mật khẩu cho tài khoản
                  <strong>%s</strong> của bạn.
                </p>
                <div style="margin:0 0 16px;padding:14px 16px;border-radius:10px;
                            background:#eff6ff;border-left:4px solid #3b82f6;color:#1e3a8a">
                  Tài khoản này <strong>đăng nhập bằng Google</strong> nên không có mật khẩu riêng
                  tại %s. Vì vậy chúng tôi không thể cấp mật khẩu tạm cho bạn.
                </div>
                <p style="margin:0 0 16px">
                  Bạn hãy quay lại trang đăng nhập và bấm nút <strong>“Đăng nhập với Google”</strong>.
                  Nếu bạn quên mật khẩu tài khoản Google, vui lòng khôi phục trực tiếp tại
                  <a href="https://accounts.google.com" style="color:#2563eb">accounts.google.com</a>.
                </p>
                <p style="margin:0 0 16px">
                  Nếu bạn <strong>không</strong> gửi yêu cầu này, bạn có thể bỏ qua email.
                </p>
                """.formatted(escape(displayName(fullName)), BRAND, BRAND));
    }

    /** Khung HTML chung cho mọi email (đã khai báo UTF-8 để hiển thị đúng tiếng Việt có dấu). */
    private String wrap(String heading, String bodyHtml) {
        return """
                <!DOCTYPE html>
                <html lang="vi">
                <head>
                  <meta charset="UTF-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1">
                  <title>%s</title>
                </head>
                <body style="margin:0;padding:24px;background:#f1f5f9;
                             font-family:'Segoe UI',Roboto,Arial,sans-serif;color:#1e293b">
                  <table role="presentation" width="100%%" cellpadding="0" cellspacing="0">
                    <tr>
                      <td align="center">
                        <table role="presentation" width="100%%" cellpadding="0" cellspacing="0"
                               style="max-width:560px;background:#ffffff;border-radius:16px;overflow:hidden;
                                      box-shadow:0 4px 16px rgba(15,23,42,.08)">
                          <tr>
                            <td style="background:#0f172a;padding:22px 28px;color:#fbbf24;
                                       font-size:19px;font-weight:700">%s</td>
                          </tr>
                          <tr>
                            <td style="padding:28px;font-size:15px;line-height:1.65">
                              <h1 style="margin:0 0 18px;font-size:20px;color:#0f172a">%s</h1>
                              %s
                              <p style="margin:24px 0 0;color:#64748b;font-size:13px">
                                Trân trọng,<br>Đội ngũ %s
                              </p>
                            </td>
                          </tr>
                          <tr>
                            <td style="padding:16px 28px;background:#f8fafc;color:#94a3b8;font-size:12px">
                              Đây là email tự động, vui lòng không trả lời email này.
                            </td>
                          </tr>
                        </table>
                      </td>
                    </tr>
                  </table>
                </body>
                </html>
                """.formatted(escape(heading), BRAND, escape(heading), bodyHtml, BRAND);
    }

    private String displayName(String fullName) {
        return StringUtils.hasText(fullName) ? fullName : "bạn";
    }

    /** Chặn HTML injection từ tên người dùng. */
    private String escape(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
