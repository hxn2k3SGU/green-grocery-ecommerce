package com.taphoa.shop.review;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface ProductReviewRepository extends JpaRepository<ProductReview, Long> {
    Page<ProductReview> findByProductIdAndIsVisibleTrueOrderByCreatedAtDesc(Long productId, Pageable pageable);
    Page<ProductReview> findAllByOrderByCreatedAtDesc(Pageable pageable);
    Optional<ProductReview> findByProductIdAndUserId(Long productId, Long userId);
    @Query("select coalesce(avg(r.rating),0), count(r) from ProductReview r where r.product.id=:productId and r.isVisible=true")
    Object[] ratingSummary(@Param("productId") Long productId);
}
