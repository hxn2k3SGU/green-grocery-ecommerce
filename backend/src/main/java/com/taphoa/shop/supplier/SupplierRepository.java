package com.taphoa.shop.supplier;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {

    Page<Supplier> findByNameContainingIgnoreCaseOrderByNameAsc(String keyword, Pageable pageable);

    Page<Supplier> findAllByOrderByNameAsc(Pageable pageable);

    /** Danh sách rút gọn để đổ vào ô chọn nhà cung cấp khi lập phiếu nhập. */
    List<Supplier> findByIsActiveTrueOrderByNameAsc();

    boolean existsByNameIgnoreCase(String name);
}
