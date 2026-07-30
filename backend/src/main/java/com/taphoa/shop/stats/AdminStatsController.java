package com.taphoa.shop.stats;

import com.taphoa.shop.stats.dto.SalesStatsResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/**
 * Thống kê doanh số và tiền lời — chỉ vai trò QUẢN LÝ.
 *
 * <p>Một endpoint duy nhất trả cả doanh số lẫn lợi nhuận: hai con số này luôn
 * được xem cùng nhau, tách ra thành hai lần gọi chỉ làm trang tải chậm hơn.
 */
@RestController
@RequestMapping("/api/admin/stats")
@RequiredArgsConstructor
@PreAuthorize("hasRole('MANAGER')")
public class AdminStatsController {

    private final StatsService statsService;

    @GetMapping
    public SalesStatsResponse getStats(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate
    ) {
        // Bỏ trống thì mặc định 30 ngày gần nhất.
        return statsService.getStats(fromDate, toDate);
    }
}
