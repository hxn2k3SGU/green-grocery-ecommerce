package com.taphoa.shop.config;

import com.taphoa.shop.employee.Employee;
import com.taphoa.shop.employee.EmployeeRepository;
import com.taphoa.shop.employee.EmployeeStatus;
import com.taphoa.shop.user.Role;
import com.taphoa.shop.user.User;
import com.taphoa.shop.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Tạo sẵn tài khoản khu quản trị cho lần chạy đầu tiên.
 *
 * <p>Chạy sau khi Flyway đã dựng xong bảng, nên hồ sơ nhân sự phải tạo ở đây
 * chứ không đặt trong migration — lúc migration chạy thì tài khoản chưa tồn tại.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private static final String MANAGER_EMAIL = "admin@taphoa.vn";
    private static final String MANAGER_PASSWORD = "Admin@123";
    private static final String STAFF_EMAIL = "nhanvien@taphoa.vn";
    private static final String STAFF_PASSWORD = "Staff@123";

    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        seed(MANAGER_EMAIL, MANAGER_PASSWORD, "Nguyễn Quản Lý", Role.MANAGER,
                "Quản lý cửa hàng", new BigDecimal("15000000"));

        seed(STAFF_EMAIL, STAFF_PASSWORD, "Trần Nhân Viên", Role.STAFF,
                "Nhân viên bán hàng", new BigDecimal("7000000"));
    }

    /**
     * Tạo tài khoản kèm hồ sơ nhân sự nếu chưa có.
     *
     * <p>Hai bước tách riêng có chủ đích: tài khoản quản lý cũ (từ trước khi tách
     * vai trò) đã tồn tại nhưng chưa có hồ sơ nhân sự — nhánh dưới bổ sung phần
     * còn thiếu mà không đụng tới mật khẩu người dùng đang dùng.
     */
    private void seed(String email, String password, String fullName, Role role,
                      String position, BigDecimal baseSalary) {
        User user = userRepository.findByEmail(email).orElse(null);

        if (user == null) {
            user = userRepository.save(User.builder()
                    .fullName(fullName)
                    .email(email)
                    .passwordHash(passwordEncoder.encode(password))
                    .role(role)
                    .build());
            log.info("Đã tạo tài khoản {}: {} / {}", role, email, password);
        }

        if (!employeeRepository.existsByUserId(user.getId())) {
            employeeRepository.save(Employee.builder()
                    .employeeCode(nextEmployeeCode())
                    .user(user)
                    .position(position)
                    .baseSalary(baseSalary)
                    .hiredAt(LocalDate.now())
                    .status(EmployeeStatus.ACTIVE)
                    .build());
            log.info("Đã tạo hồ sơ nhân sự cho {}", email);
        }
    }

    private String nextEmployeeCode() {
        long next = employeeRepository.count() + 1;
        String code;
        do {
            code = String.format("NV%03d", next++);
        } while (employeeRepository.existsByEmployeeCode(code));
        return code;
    }
}
