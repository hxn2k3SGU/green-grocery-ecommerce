package com.taphoa.shop.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChatRequest(
        @NotBlank(message = "Vui lòng nhập nội dung")
        @Size(max = 300, message = "Nội dung tối đa 300 ký tự")
        String message
) {
}
