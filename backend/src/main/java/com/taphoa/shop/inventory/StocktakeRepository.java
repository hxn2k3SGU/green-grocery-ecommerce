package com.taphoa.shop.inventory;

import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import jakarta.persistence.LockModeType;
import java.util.Optional;

public interface StocktakeRepository extends JpaRepository<Stocktake, Long> {
    Page<Stocktake> findAllByOrderByCreatedAtDesc(Pageable pageable);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select s from Stocktake s where s.id=:id")
    Optional<Stocktake> findByIdForUpdate(Long id);
}
