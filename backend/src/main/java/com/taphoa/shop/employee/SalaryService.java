package com.taphoa.shop.employee;

import com.taphoa.shop.common.PageResponse;
import com.taphoa.shop.common.exception.BadRequestException;
import com.taphoa.shop.common.exception.ConflictException;
import com.taphoa.shop.common.exception.ResourceNotFoundException;
import com.taphoa.shop.employee.dto.SalaryPaymentRequest;
import com.taphoa.shop.employee.dto.SalaryPaymentResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SalaryService {

    private final SalaryPaymentRepository salaryPaymentRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeService employeeService;

    @Transactional(readOnly = true)
    public PageResponse<SalaryPaymentResponse> findAll(Integer year, Integer month, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<SalaryPayment> result = (year != null && month != null)
                ? salaryPaymentRepository.findByPeriodYearAndPeriodMonthOrderByEmployeeEmployeeCodeAsc(
                        year, month, pageable)
                : salaryPaymentRepository.findAllByOrderByPeriodYearDescPeriodMonthDescIdDesc(pageable);
        return PageResponse.of(result.map(SalaryPaymentResponse::from));
    }

    @Transactional(readOnly = true)
    public SalaryPaymentResponse findById(Long id) {
        return SalaryPaymentResponse.from(getOrThrow(id));
    }

    @Transactional
    public SalaryPaymentResponse create(SalaryPaymentRequest request) {
        Employee employee = employeeService.getOrThrow(request.employeeId());

        if (salaryPaymentRepository.existsByEmployeeIdAndPeriodYearAndPeriodMonth(
                employee.getId(), request.periodYear(), request.periodMonth())) {
            throw new ConflictException(
                    "Nhân viên này đã có bảng lương tháng "
                            + request.periodMonth() + "/" + request.periodYear()
            );
        }

        return SalaryPaymentResponse.from(salaryPaymentRepository.save(build(employee, request)));
    }

    /**
     * Lập bảng lương hàng loạt cho toàn bộ nhân viên đang làm việc trong một tháng.
     * Ai đã có bảng lương tháng đó thì bỏ qua, không báo lỗi — nhờ vậy bấm lại
     * lần nữa vẫn an toàn (ví dụ có nhân viên mới vào giữa tháng).
     */
    @Transactional
    public List<SalaryPaymentResponse> generateForPeriod(int year, int month) {
        if (month < 1 || month > 12) {
            throw new BadRequestException("Tháng phải nằm trong khoảng 1 đến 12");
        }

        List<SalaryPayment> created = new ArrayList<>();
        for (Employee employee : employeeRepository.findByStatusOrderByEmployeeCodeAsc(EmployeeStatus.ACTIVE)) {
            if (salaryPaymentRepository.existsByEmployeeIdAndPeriodYearAndPeriodMonth(
                    employee.getId(), year, month)) {
                continue;
            }
            created.add(salaryPaymentRepository.save(build(
                    employee,
                    new SalaryPaymentRequest(employee.getId(), month, year, null, null, null)
            )));
        }

        if (created.isEmpty()) {
            throw new BadRequestException(
                    "Tất cả nhân viên đang làm việc đều đã có bảng lương tháng " + month + "/" + year
            );
        }
        return created.stream().map(SalaryPaymentResponse::from).toList();
    }

    @Transactional
    public SalaryPaymentResponse update(Long id, SalaryPaymentRequest request) {
        SalaryPayment salary = getOrThrow(id);

        // Đã chi tiền rồi thì con số phải đứng yên, nếu không sổ sách không khớp
        // với tiền thực tế đã trả.
        if (salary.getStatus() == SalaryStatus.PAID) {
            throw new BadRequestException("Bảng lương đã trả không sửa được nữa");
        }

        salary.setBonus(orZero(request.bonus()));
        salary.setDeduction(orZero(request.deduction()));
        salary.setNote(StringUtils.hasText(request.note()) ? request.note().trim() : null);
        salary.recalculateNetAmount();

        return SalaryPaymentResponse.from(salaryPaymentRepository.save(salary));
    }

    /** Đánh dấu đã chi lương. Bấm lại lần nữa không làm gì thêm. */
    @Transactional
    public SalaryPaymentResponse markPaid(Long id) {
        SalaryPayment salary = getOrThrow(id);
        if (salary.getStatus() == SalaryStatus.PAID) {
            return SalaryPaymentResponse.from(salary);
        }
        salary.setStatus(SalaryStatus.PAID);
        salary.setPaidAt(OffsetDateTime.now());
        return SalaryPaymentResponse.from(salaryPaymentRepository.save(salary));
    }

    @Transactional
    public void delete(Long id) {
        SalaryPayment salary = getOrThrow(id);
        if (salary.getStatus() == SalaryStatus.PAID) {
            throw new BadRequestException("Bảng lương đã trả không xoá được");
        }
        salaryPaymentRepository.delete(salary);
    }

    private SalaryPayment build(Employee employee, SalaryPaymentRequest request) {
        SalaryPayment salary = SalaryPayment.builder()
                .employee(employee)
                // Chụp lương cơ bản tại thời điểm lập — tăng lương sau này không
                // được làm thay đổi bảng lương đã lập.
                .baseSalary(employee.getBaseSalary())
                .periodMonth(request.periodMonth())
                .periodYear(request.periodYear())
                .bonus(orZero(request.bonus()))
                .deduction(orZero(request.deduction()))
                .note(StringUtils.hasText(request.note()) ? request.note().trim() : null)
                .build();
        salary.recalculateNetAmount();
        return salary;
    }

    private SalaryPayment getOrThrow(Long id) {
        return salaryPaymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bảng lương"));
    }

    private static BigDecimal orZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
