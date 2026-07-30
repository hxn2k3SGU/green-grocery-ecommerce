package com.taphoa.shop.employee;

import com.taphoa.shop.common.PageResponse;
import com.taphoa.shop.common.exception.BadRequestException;
import com.taphoa.shop.common.exception.ConflictException;
import com.taphoa.shop.common.exception.ResourceNotFoundException;
import com.taphoa.shop.employee.dto.EmployeeRequest;
import com.taphoa.shop.employee.dto.EmployeeResponse;
import com.taphoa.shop.order.OrderRepository;
import com.taphoa.shop.user.Role;
import com.taphoa.shop.user.User;
import com.taphoa.shop.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final SalaryPaymentRepository salaryPaymentRepository;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public PageResponse<EmployeeResponse> findAll(EmployeeStatus status, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Employee> result = status != null
                ? employeeRepository.findByStatusOrderByEmployeeCodeAsc(status, pageable)
                : employeeRepository.findAllByOrderByEmployeeCodeAsc(pageable);
        return PageResponse.of(result.map(EmployeeResponse::from));
    }

    /** Danh sách đang làm việc — dùng cho ô chọn nhân viên khi lập bảng lương. */
    @Transactional(readOnly = true)
    public List<EmployeeResponse> findActive() {
        return employeeRepository.findByStatusOrderByEmployeeCodeAsc(EmployeeStatus.ACTIVE)
                .stream()
                .map(EmployeeResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public EmployeeResponse findById(Long id) {
        return EmployeeResponse.from(getOrThrow(id));
    }

    /**
     * Tạo nhân viên: mở tài khoản đăng nhập rồi gắn hồ sơ nhân sự vào đó.
     * Hai việc nằm chung một giao dịch — hỏng bước nào thì không sót lại tài khoản mồ côi.
     */
    @Transactional
    public EmployeeResponse create(EmployeeRequest request) {
        String email = normalizeEmail(request.email());

        if (!StringUtils.hasText(request.password())) {
            throw new BadRequestException("Vui lòng đặt mật khẩu đăng nhập cho nhân viên mới");
        }
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Email này đã được dùng cho một tài khoản khác");
        }

        User user = userRepository.save(User.builder()
                .fullName(request.fullName().trim())
                .email(email)
                .passwordHash(passwordEncoder.encode(request.password()))
                .phone(trimToNull(request.phone()))
                .role(Role.valueOf(request.role()))
                .build());

        Employee employee = Employee.builder()
                .employeeCode(generateEmployeeCode())
                .user(user)
                .position(request.position().trim())
                .baseSalary(request.baseSalary())
                .hiredAt(request.hiredAt() != null ? request.hiredAt() : LocalDate.now())
                .status(parseStatus(request.status()))
                .note(trimToNull(request.note()))
                .build();

        return EmployeeResponse.from(employeeRepository.save(employee));
    }

    @Transactional
    public EmployeeResponse update(Long id, EmployeeRequest request, Long currentUserId) {
        Employee employee = getOrThrow(id);
        User user = employee.getUser();
        String email = normalizeEmail(request.email());

        if (!user.getEmail().equals(email) && userRepository.existsByEmail(email)) {
            throw new ConflictException("Email này đã được dùng cho một tài khoản khác");
        }

        Role newRole = Role.valueOf(request.role());
        EmployeeStatus newStatus = parseStatus(request.status());

        // Không cho tự hạ quyền chính mình: người quản lý đang thao tác mà chuyển
        // mình thành nhân viên sẽ mất luôn quyền vào trang này ngay lập tức.
        if (user.getId().equals(currentUserId) && newRole != Role.MANAGER) {
            throw new BadRequestException("Không thể tự hạ quyền tài khoản đang đăng nhập");
        }
        if (user.getId().equals(currentUserId) && newStatus == EmployeeStatus.INACTIVE) {
            throw new BadRequestException("Không thể tự cho tài khoản đang đăng nhập nghỉ việc");
        }
        // Hạ quyền người quản lý cuối cùng sẽ khiến không còn ai vào được khu quản lý.
        if (user.getRole() == Role.MANAGER && newRole != Role.MANAGER) {
            requireNotLastManager();
        }

        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPhone(trimToNull(request.phone()));
        user.setRole(newRole);
        // Mật khẩu chỉ đổi khi quản lý thực sự nhập ô mật khẩu; để trống là giữ nguyên.
        if (StringUtils.hasText(request.password())) {
            user.setPasswordHash(passwordEncoder.encode(request.password()));
            // Cắt mọi phiên đăng nhập cũ của nhân viên này (JWT mang claim pwdAt).
            user.setPasswordChangedAt(java.time.OffsetDateTime.now());
            user.clearTempPassword();
        }
        userRepository.save(user);

        employee.setPosition(request.position().trim());
        employee.setBaseSalary(request.baseSalary());
        if (request.hiredAt() != null) {
            employee.setHiredAt(request.hiredAt());
        }
        employee.setStatus(newStatus);
        employee.setNote(trimToNull(request.note()));

        return EmployeeResponse.from(employeeRepository.save(employee));
    }

    @Transactional
    public void delete(Long id, Long currentUserId) {
        Employee employee = getOrThrow(id);
        User user = employee.getUser();

        if (user.getId().equals(currentUserId)) {
            throw new BadRequestException("Không thể xoá tài khoản đang đăng nhập");
        }
        if (user.getRole() == Role.MANAGER) {
            requireNotLastManager();
        }

        // Các trường hợp dưới đây phải giữ lại hồ sơ để dữ liệu cũ không mất ý nghĩa.
        long salaryCount = salaryPaymentRepository.countByEmployeeId(id);
        if (salaryCount > 0) {
            throw new BadRequestException(
                    "Nhân viên này đã có " + salaryCount + " bảng lương nên không xoá được. "
                            + "Hãy chuyển sang trạng thái Đã nghỉ việc."
            );
        }
        long orderCount = orderRepository.countByCreatedById(user.getId());
        if (orderCount > 0) {
            throw new BadRequestException(
                    "Nhân viên này đã lập " + orderCount + " hoá đơn nên không xoá được. "
                            + "Hãy chuyển sang trạng thái Đã nghỉ việc."
            );
        }

        // employees có khoá ngoại ON DELETE CASCADE tới users: xoá tài khoản là
        // hồ sơ nhân sự đi theo, không sót bản ghi mồ côi.
        employeeRepository.delete(employee);
        userRepository.delete(user);
    }

    public Employee getOrThrow(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nhân viên"));
    }

    private void requireNotLastManager() {
        if (userRepository.countByRole(Role.MANAGER) <= 1) {
            throw new BadRequestException(
                    "Đây là người quản lý duy nhất. Hãy bổ nhiệm một quản lý khác trước."
            );
        }
    }

    /** Sinh mã NV001, NV002... dựa trên số nhân viên hiện có, bỏ qua mã đã tồn tại. */
    private String generateEmployeeCode() {
        long next = employeeRepository.count() + 1;
        String code;
        do {
            code = String.format("NV%03d", next++);
        } while (employeeRepository.existsByEmployeeCode(code));
        return code;
    }

    private static EmployeeStatus parseStatus(String status) {
        return StringUtils.hasText(status) ? EmployeeStatus.valueOf(status) : EmployeeStatus.ACTIVE;
    }

    /** Email luôn lưu chữ thường — khớp với chỉ mục duy nhất ux_users_email_lower (V4). */
    private static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
