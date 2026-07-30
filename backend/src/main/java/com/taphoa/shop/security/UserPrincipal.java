package com.taphoa.shop.security;

import com.taphoa.shop.user.AuthProvider;
import com.taphoa.shop.user.User;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;

@Getter
public class UserPrincipal implements UserDetails {

    private final Long id;
    private final String email;
    private final String passwordHash;
    private final String role;
    private final AuthProvider provider;
    /** Cờ đọc lại từ DB mỗi request, dùng cho {@code MustChangePasswordFilter}. */
    private final boolean mustChangePassword;
    /** Mốc đổi mật khẩu gần nhất, đọc từ DB để đối chiếu với claim trong JWT. */
    private final OffsetDateTime passwordChangedAt;

    public UserPrincipal(User user) {
        this.id = user.getId();
        this.email = user.getEmail();
        this.passwordHash = user.getPasswordHash();
        this.role = user.getRole().name();
        this.provider = user.getProvider();
        this.mustChangePassword = user.isMustChangePassword();
        this.passwordChangedAt = user.getPasswordChangedAt();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }
}
