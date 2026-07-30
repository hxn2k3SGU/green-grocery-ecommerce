package com.taphoa.shop.chat;

import com.taphoa.shop.chat.dto.ChatRequest;
import com.taphoa.shop.chat.dto.ChatResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @PostMapping("/message")
    public ChatResponse message(@Valid @RequestBody ChatRequest request) {
        return chatService.handle(request.message());
    }
}
