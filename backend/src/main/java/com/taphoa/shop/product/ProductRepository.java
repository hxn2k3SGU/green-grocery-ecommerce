package com.taphoa.shop.product;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {
    /**
     * Khóa các dòng sản phẩm trong suốt transaction đang gọi.
     * ORDER BY giúp các giao dịch khóa nhiều sản phẩm theo cùng một thứ tự.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id IN :ids ORDER BY p.id")
    List<Product> findAllByIdForUpdate(@Param("ids") List<Long> ids);

    Optional<Product> findBySlugAndIsActiveTrue(String slug);

    Optional<Product> findBySlug(String slug);

    boolean existsBySlug(String slug);

    List<Product> findTop8ByIsFeaturedTrueAndIsActiveTrueOrderByCreatedAtDesc();

    /*
     * Ba truy vấn dưới đây nhận :keyword là CHUỖI RỖNG khi không lọc, chứ không nhận NULL.
     *
     * Lý do: cách viết quen thuộc ":keyword IS NULL OR ..." khiến Hibernate sinh ra
     * "? is null", và PostgreSQL không suy được kiểu của tham số trần đó nên mặc định
     * coi là bytea — câu truy vấn vỡ với lỗi "function lower(bytea) does not exist".
     * Dùng chuỗi rỗng thì LIKE '%%' khớp mọi dòng, vừa tránh được vấn đề vừa dễ đọc hơn.
     *
     * COALESCE quanh sku là bắt buộc: sku có thể NULL, mà "NULL LIKE '%%'" cho ra NULL
     * chứ không phải true.
     */

    /** Bảng tồn kho. Truyền chuỗi rỗng để lấy toàn bộ. */
    @Query("""
            SELECT p FROM Product p
             WHERE LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(COALESCE(p.sku, '')) LIKE LOWER(CONCAT('%', :keyword, '%'))
            """)
    Page<Product> findForInventory(@Param("keyword") String keyword, Pageable pageable);

    /** Chỉ những sản phẩm sắp hết hoặc đã hết hàng. */
    @Query("""
            SELECT p FROM Product p
             WHERE p.stockQuantity <= p.minStockQuantity
               AND (LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
                    OR LOWER(COALESCE(p.sku, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))
            """)
    Page<Product> findLowStock(
            @Param("keyword") String keyword,
            Pageable pageable
    );

    /** Tìm nhanh sản phẩm khi bán tại quầy — chỉ hàng đang kinh doanh. */
    @Query("""
            SELECT p FROM Product p
             WHERE p.isActive = true
               AND (LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
                    OR LOWER(COALESCE(p.sku, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))
             ORDER BY p.name ASC
            """)
    List<Product> searchForPos(@Param("keyword") String keyword, Pageable pageable);
}
