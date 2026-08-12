package com.taphoa.shop.security;

import com.taphoa.shop.user.User;
import org.junit.jupiter.api.Test;
import java.time.OffsetDateTime;
import java.util.Optional;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class AuthSessionServiceTests {
    @Test
    void revokedSessionIsNoLongerActive() {
        AuthSessionRepository repository = mock(AuthSessionRepository.class);
        AuthSessionService service = new AuthSessionService(repository);
        User user = User.builder().id(4L).build();
        AuthSession session = AuthSession.builder().id("session-1").user(user)
                .expiresAt(OffsetDateTime.now().plusHours(1)).build();
        when(repository.findById("session-1")).thenReturn(Optional.of(session));
        assertThat(service.isActive("session-1", 4L)).isTrue();
        service.revoke("session-1", 4L);
        assertThat(service.isActive("session-1", 4L)).isFalse();
    }
}
