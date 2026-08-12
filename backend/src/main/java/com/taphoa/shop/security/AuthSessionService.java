package com.taphoa.shop.security;

import com.taphoa.shop.common.exception.ResourceNotFoundException;
import com.taphoa.shop.security.dto.AuthSessionResponse;
import com.taphoa.shop.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.OffsetDateTime;
import java.util.List;

@Service @RequiredArgsConstructor
public class AuthSessionService {
    private final AuthSessionRepository repository;
    @Transactional public void create(String id, User user, OffsetDateTime expiresAt, String ip, String userAgent) {
        repository.save(AuthSession.builder().id(id).user(user).expiresAt(expiresAt).ipAddress(trim(ip, 64))
                .userAgent(trim(userAgent, 500)).build());
    }
    @Transactional(readOnly = true) public boolean isActive(String id, Long userId) {
        if (id == null) return false;
        return repository.findById(id).filter(s -> s.getUser().getId().equals(userId))
                .filter(s -> s.getRevokedAt() == null && s.getExpiresAt().isAfter(OffsetDateTime.now())).isPresent();
    }
    @Transactional(readOnly = true) public List<AuthSessionResponse> list(Long userId, String current) {
        return repository.findByUserIdOrderByCreatedAtDesc(userId).stream().map(s -> AuthSessionResponse.from(s, current)).toList();
    }
    @Transactional public void revoke(String id, Long userId) {
        AuthSession session = repository.findById(id).filter(s -> s.getUser().getId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiên đăng nhập"));
        if (session.getRevokedAt() == null) session.setRevokedAt(OffsetDateTime.now());
    }
    @Transactional public void revokeOthers(Long userId, String current) {
        repository.findByUserIdOrderByCreatedAtDesc(userId).stream().filter(s -> !s.getId().equals(current))
                .filter(s -> s.getRevokedAt() == null).forEach(s -> s.setRevokedAt(OffsetDateTime.now()));
    }
    private String trim(String value, int max) { return value == null ? null : value.substring(0, Math.min(value.length(), max)); }
}
