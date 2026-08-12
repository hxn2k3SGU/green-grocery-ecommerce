package com.taphoa.shop.review;

import com.taphoa.shop.common.PageResponse;
import com.taphoa.shop.common.exception.*;
import com.taphoa.shop.order.*;
import com.taphoa.shop.product.*;
import com.taphoa.shop.review.dto.*;
import com.taphoa.shop.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.*;

@Service @RequiredArgsConstructor
public class ReviewService {
    private final ProductReviewRepository repository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public PageResponse<ReviewResponse> publicReviews(Long productId, int page, int size) {
        return PageResponse.of(repository.findByProductIdAndIsVisibleTrueOrderByCreatedAtDesc(productId,
                PageRequest.of(page, size)).map(ReviewResponse::from));
    }
    @Transactional(readOnly = true)
    public PageResponse<ReviewResponse> admin(int page, int size) {
        return PageResponse.of(repository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size)).map(ReviewResponse::from));
    }
    @Transactional
    public ReviewResponse save(Long productId, Long userId, ReviewRequest request) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm"));
        Order purchased = orderRepository.findCompletedPurchasesForReview(userId, productId, PageRequest.of(0, 1))
                .stream().findFirst().orElseThrow(() -> new BadRequestException("Bạn chỉ có thể đánh giá sản phẩm đã mua và nhận hàng"));
        ProductReview review = repository.findByProductIdAndUserId(productId, userId).orElseGet(() ->
                ProductReview.builder().product(product).user(userRepository.getReferenceById(userId)).order(purchased).build());
        review.setRating(request.rating()); review.setTitle(trim(request.title())); review.setComment(trim(request.comment()));
        review.setIsVisible(true);
        ReviewResponse response = ReviewResponse.from(repository.saveAndFlush(review));
        updateSummary(product);
        return response;
    }
    @Transactional
    public ReviewResponse visibility(Long id, boolean visible) {
        ProductReview review = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đánh giá"));
        review.setIsVisible(visible); ReviewResponse response = ReviewResponse.from(repository.saveAndFlush(review));
        updateSummary(review.getProduct()); return response;
    }
    private void updateSummary(Product product) {
        Object[] row = repository.ratingSummary(product.getId());
        Object[] values = row.length == 1 && row[0] instanceof Object[] nested ? nested : row;
        BigDecimal average = values[0] instanceof BigDecimal decimal ? decimal : new BigDecimal(values[0].toString());
        int count = ((Number) values[1]).intValue();
        product.setRatingAverage(average.setScale(2, RoundingMode.HALF_UP)); product.setReviewCount(count);
        productRepository.save(product);
    }
    private String trim(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
