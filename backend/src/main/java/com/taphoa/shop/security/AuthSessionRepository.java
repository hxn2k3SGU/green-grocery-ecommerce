package com.taphoa.shop.security;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AuthSessionRepository extends JpaRepository<AuthSession, String> {
    List<AuthSession> findByUserIdOrderByCreatedAtDesc(Long userId);
}
