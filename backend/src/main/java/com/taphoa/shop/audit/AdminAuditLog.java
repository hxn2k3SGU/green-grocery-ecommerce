package com.taphoa.shop.audit;

import com.taphoa.shop.user.User;
import jakarta.persistence.*;
import lombok.*;
import java.time.OffsetDateTime;

@Entity @Table(name = "admin_audit_logs")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AdminAuditLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "actor_id") private User actor;
    @Column(name = "actor_email", length = 150) private String actorEmail;
    @Column(name = "http_method", nullable = false, length = 10) private String httpMethod;
    @Column(name = "request_path", nullable = false, length = 500) private String requestPath;
    @Column(name = "response_status", nullable = false) private Integer responseStatus;
    @Column(name = "ip_address", length = 64) private String ipAddress;
    @Column(name = "created_at", nullable = false, updatable = false) private OffsetDateTime createdAt;
    @PrePersist void create() { if (createdAt == null) createdAt = OffsetDateTime.now(); }
}
