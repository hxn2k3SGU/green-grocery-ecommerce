package com.taphoa.shop.user;

import com.taphoa.shop.common.exception.BadRequestException;
import com.taphoa.shop.common.exception.ResourceNotFoundException;
import com.taphoa.shop.order.OrderRepository;
import com.taphoa.shop.order.OrderStatus;
import com.taphoa.shop.user.dto.ChangePasswordRequest;
import com.taphoa.shop.user.dto.UpdateProfileRequest;
import com.taphoa.shop.user.dto.UserProfileResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(Long userId) {
        User user = getUserOrThrow(userId);
        return toProfile(user);
    }

    @Transactional
    public UserProfileResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = getUserOrThrow(userId);

        user.setFullName(request.fullName().trim());
        // Ô số điện thoại không bắt buộc: chuỗi rỗng được lưu thành null cho sạch dữ liệu.
        user.setPhone(StringUtils.hasText(request.phone()) ? request.phone().trim() : null);

        return toProfile(userRepository.save(user));
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = getUserOrThrow(userId);

        // Tài khoản Google không có password_hash nên không có gì để đổi.
        if (user.getProvider() == AuthProvider.GOOGLE) {
            throw new BadRequestException("Tài khoản đăng nhập bằng Google không có mật khẩu để đổi.");
        }

        // "Mật khẩu hiện tại" có thể là mật khẩu thật HOẶC mật khẩu tạm còn hạn — người dùng
        // vừa đăng nhập bằng mật khẩu tạm thì đó chính là thứ duy nhất họ đang có trong tay.
        boolean matchesReal = user.getPasswordHash() != null
                && passwordEncoder.matches(request.currentPassword(), user.getPasswordHash());
        boolean matchesTemp = user.hasValidTempPassword()
                && passwordEncoder.matches(request.currentPassword(), user.getTempPasswordHash());

        if (!matchesReal && !matchesTemp) {
            throw new BadRequestException("Mật khẩu hiện tại không đúng");
        }

        if (user.getPasswordHash() != null
                && passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Mật khẩu mới phải khác mật khẩu hiện tại");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        // Vô hiệu hoá mật khẩu tạm ngay: nếu để lại, thư cũ trong hộp thư vẫn đăng nhập được.
        user.clearTempPassword();
        // Đổi xong thì gỡ khoá: người dùng được gọi lại toàn bộ API bình thường.
        user.setMustChangePassword(false);
        // Mốc mới khiến mọi JWT phát trước đó bị từ chối — cắt đứt các phiên đăng nhập cũ.
        user.setPasswordChangedAt(OffsetDateTime.now());
        userRepository.save(user);
    }

    private UserProfileResponse toProfile(User user) {
        long totalOrders = orderRepository.countByUserId(user.getId());
        BigDecimal totalSpent = orderRepository
                .sumTotalByUserIdExcludingStatus(user.getId(), OrderStatus.CANCELLED);
        return UserProfileResponse.from(user, totalOrders, totalSpent);
    }

    private User getUserOrThrow(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản"));
    }
}
