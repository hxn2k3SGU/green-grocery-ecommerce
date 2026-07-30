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
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

@Service
public class UploadService {

    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png", "image/webp", "image/gif");

    private final Path uploadDir;
    private final String publicUrl;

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

            String extension = extractExtension(file.getOriginalFilename());
            String filename = UUID.randomUUID() + extension;
            Path target = uploadDir.resolve(filename).normalize();

            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }

            return publicUrl + "/uploads/" + filename;
        } catch (IOException e) {
            throw new IllegalStateException("Không thể lưu tệp ảnh", e);
        }
    }

    private String extractExtension(String originalFilename) {
        if (!StringUtils.hasText(originalFilename) || !originalFilename.contains(".")) {
            return "";
        }
        return originalFilename.substring(originalFilename.lastIndexOf('.'));
    }
}
