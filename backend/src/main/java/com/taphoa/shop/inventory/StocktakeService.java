package com.taphoa.shop.inventory;

import com.taphoa.shop.common.PageResponse;
import com.taphoa.shop.common.exception.*;
import com.taphoa.shop.inventory.dto.*;
import com.taphoa.shop.product.*;
import com.taphoa.shop.user.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service @RequiredArgsConstructor
public class StocktakeService {
    private final StocktakeRepository repository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final InventoryMovementService movementService;
    @Transactional(readOnly = true) public PageResponse<StocktakeResponse> list(int page, int size) {
        return PageResponse.of(repository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size)).map(StocktakeResponse::from));
    }
    @Transactional(readOnly = true) public StocktakeResponse get(Long id) {
        return StocktakeResponse.from(repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiếu kiểm kê")));
    }
    @Transactional public StocktakeResponse create(StocktakeRequest request, Long actorId) {
        List<Long> ids = request.items().stream().map(StocktakeRequest.Item::productId).distinct().sorted().toList();
        if (ids.size() != request.items().size()) throw new BadRequestException("Sản phẩm kiểm kê bị lặp");
        Map<Long, Product> products = productRepository.findAllById(ids).stream().collect(Collectors.toMap(Product::getId, Function.identity()));
        Stocktake value = Stocktake.builder().code(code()).note(trim(request.note()))
                .createdBy(userRepository.getReferenceById(actorId)).build();
        for (StocktakeRequest.Item item : request.items()) {
            Product product = products.get(item.productId());
            if (product == null) throw new ResourceNotFoundException("Không tìm thấy sản phẩm: " + item.productId());
            value.addItem(StocktakeItem.builder().product(product).expectedQuantity(product.getStockQuantity())
                    .countedQuantity(item.countedQuantity()).build());
        }
        return StocktakeResponse.from(repository.save(value));
    }
    @Transactional public StocktakeResponse complete(Long id, Long actorId) {
        Stocktake value = repository.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiếu kiểm kê"));
        if (value.getStatus() != StocktakeStatus.DRAFT) throw new BadRequestException("Phiếu kiểm kê đã được xử lý");
        List<Long> ids = value.getItems().stream().map(i -> i.getProduct().getId()).distinct().sorted().toList();
        Map<Long, Product> products = productRepository.findAllByIdForUpdate(ids).stream().collect(Collectors.toMap(Product::getId, Function.identity()));
        User actor = userRepository.getReferenceById(actorId);
        for (StocktakeItem item : value.getItems()) {
            Product product = products.get(item.getProduct().getId()); int before = product.getStockQuantity();
            product.setStockQuantity(item.getCountedQuantity()); productRepository.save(product);
            movementService.record(product, InventoryMovementType.STOCKTAKE, before, item.getCountedQuantity(),
                    "STOCKTAKE", value.getCode(), actor, "Chốt phiếu kiểm kê " + value.getCode());
        }
        value.setStatus(StocktakeStatus.COMPLETED); value.setCompletedBy(actor); value.setCompletedAt(OffsetDateTime.now());
        return StocktakeResponse.from(repository.save(value));
    }
    @Transactional public StocktakeResponse cancel(Long id) {
        Stocktake value = repository.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiếu kiểm kê"));
        if (value.getStatus() != StocktakeStatus.DRAFT) throw new BadRequestException("Chỉ hủy được phiếu nháp");
        value.setStatus(StocktakeStatus.CANCELLED); return StocktakeResponse.from(value);
    }
    private String code() { return "KK" + OffsetDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + String.format("%03d", java.util.concurrent.ThreadLocalRandom.current().nextInt(1000)); }
    private String trim(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
