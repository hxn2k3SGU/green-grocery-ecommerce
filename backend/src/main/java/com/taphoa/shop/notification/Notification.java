package com.taphoa.shop.notification;

import com.taphoa.shop.user.User;
import jakarta.persistence.*;
import lombok.*;
import java.time.OffsetDateTime;

@Entity @Table(name = "notifications")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Notification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id") private User user;
    @Column(name = "notification_type", nullable = false, length = 40) private String notificationType;
    @Column(nullable = false, length = 200) private String title;
    @Column(nullable = false, length = 1000) private String message;
    @Column(name = "action_url", length = 500) private String actionUrl;
    @Column(name = "is_read", nullable = false) @Builder.Default private Boolean isRead = false;
    @Column(name = "created_at", nullable = false, updatable = false) private OffsetDateTime createdAt;
    @Column(name = "read_at") private OffsetDateTime readAt;
    @PrePersist void create() { if (createdAt == null) createdAt = OffsetDateTime.now(); }
}
