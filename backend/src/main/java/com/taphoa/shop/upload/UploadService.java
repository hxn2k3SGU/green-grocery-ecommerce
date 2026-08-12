package com.taphoa.shop.upload;

import com.taphoa.shop.common.exception.BadRequestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.util.Set;
import java.util.UUID;

@Service
public class UploadService {

    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png", "image/webp", "image/gif");

    private final Path uploadDir;
    private final String publicUrl;
    private static final int MAX_DIMENSION = 1600;
    private static final long MAX_PIXELS = 25_000_000L;

    public UploadService(
            @Value("${app.upload.dir}") String uploadDir,
            @Value("${app.public-url}") String publicUrl
    ) {
        this.uploadDir = Path.of(uploadDir);
        this.publicUrl = publicUrl;
    }

    public String store(MultipartFile file) {
        if (file.isEmpty()) {
            throw new BadRequestException("Vui lòng chọn một tệp ảnh");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType)) {
            throw new BadRequestException("Chỉ chấp nhận ảnh định dạng JPEG, PNG, WEBP hoặc GIF");
        }

        try {
            Files.createDirectories(uploadDir);

            BufferedImage source;
            try (InputStream in = file.getInputStream()) { source = ImageIO.read(in); }
            if (source == null) throw new BadRequestException("Nội dung tệp không phải ảnh hợp lệ");
            if ((long) source.getWidth() * source.getHeight() > MAX_PIXELS) {
                throw new BadRequestException("Kích thước ảnh quá lớn");
            }
            double scale = Math.min(1d, (double) MAX_DIMENSION / Math.max(source.getWidth(), source.getHeight()));
            int width = Math.max(1, (int) Math.round(source.getWidth() * scale));
            int height = Math.max(1, (int) Math.round(source.getHeight() * scale));
            boolean alpha = source.getColorModel().hasAlpha();
            BufferedImage optimized = new BufferedImage(width, height,
                    alpha ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = optimized.createGraphics();
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.drawImage(source, 0, 0, width, height, null);
            graphics.dispose();
            String extension = alpha ? ".png" : ".jpg";
            String filename = UUID.randomUUID() + extension;
            Path target = uploadDir.resolve(filename).normalize();
            if (!ImageIO.write(optimized, alpha ? "png" : "jpeg", target.toFile())) {
                throw new BadRequestException("Không thể chuyển đổi định dạng ảnh");
            }

            return publicUrl + "/uploads/" + filename;
        } catch (IOException e) {
            throw new IllegalStateException("Không thể lưu tệp ảnh", e);
        }
    }

}
