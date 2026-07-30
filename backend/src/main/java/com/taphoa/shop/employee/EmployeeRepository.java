package com.taphoa.shop.employee;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    Page<Employee> findAllByOrderByEmployeeCodeAsc(Pageable pageable);

    Page<Employee> findByStatusOrderByEmployeeCodeAsc(EmployeeStatus status, Pageable pageable);

    Optional<Employee> findByUserId(Long userId);

    boolean existsByEmployeeCode(String employeeCode);

    boolean existsByUserId(Long userId);

    /** Danh sách đang làm việc — dùng khi lập bảng lương hàng loạt. */
    List<Employee> findByStatusOrderByEmployeeCodeAsc(EmployeeStatus status);

    long countByStatus(EmployeeStatus status);
}
