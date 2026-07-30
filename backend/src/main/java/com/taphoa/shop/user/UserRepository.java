package com.taphoa.shop.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    /** Dùng để chặn xoá/hạ quyền người quản lý cuối cùng, tránh khoá cửa chính hệ thống. */
    long countByRole(Role role);
}
