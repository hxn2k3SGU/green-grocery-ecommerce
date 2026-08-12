package com.taphoa.shop.notification;

import com.taphoa.shop.common.PageResponse;
import com.taphoa.shop.common.exception.ResourceNotFoundException;
import com.taphoa.shop.notification.dto.NotificationResponse;
import com.taphoa.shop.user.User;
import com.taphoa.shop.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.OffsetDateTime;

@Service @RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepository repository;
    private final UserRepository userRepository;
    @Transactional public void create(User user, String type, String title, String message, String actionUrl) {
        if (user == null) return;
        repository.save(Notification.builder().user(user).notificationType(type).title(title)
                .message(message).actionUrl(actionUrl).build());
    }
    @Transactional(readOnly = true) public PageResponse<NotificationResponse> list(Long userId, int page, int size) {
        return PageResponse.of(repository.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(page, size))
                .map(NotificationResponse::from));
    }
    @Transactional(readOnly = true) public long unread(Long userId) { return repository.countByUserIdAndIsReadFalse(userId); }
    @Transactional public NotificationResponse read(Long id, Long userId) {
        Notification value = repository.findById(id).filter(n -> n.getUser().getId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thông báo"));
        if (!Boolean.TRUE.equals(value.getIsRead())) { value.setIsRead(true); value.setReadAt(OffsetDateTime.now()); }
        return NotificationResponse.from(value);
    }
}
