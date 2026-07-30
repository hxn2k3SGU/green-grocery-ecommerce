package com.taphoa.shop.stats;

import com.taphoa.shop.common.exception.BadRequestException;
import com.taphoa.shop.employee.SalaryPaymentRepository;
import com.taphoa.shop.purchase.PurchaseOrderRepository;
import com.taphoa.shop.stats.dto.SalesStatsResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.OffsetDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StatsService {

    /** Cửa hàng ở Việt Nam — mọi phép cắt ngày phải theo múi giờ này. */
    private static final ZoneId SHOP_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final int TOP_PRODUCT_ROWS = 10;
    private static final int MAX_RANGE_DAYS = 366;

    private final StatsRepository statsRepository;
    private final SalaryPaymentRepository salaryPaymentRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;

    @Transactional(readOnly = true)
    public SalesStatsResponse getStats(LocalDate fromDate, LocalDate toDate) {
        LocalDate to = toDate != null ? toDate : LocalDate.now(SHOP_ZONE);
        LocalDate from = fromDate != null ? fromDate : to.minusDays(29);

        if (from.isAfter(to)) {
            throw new BadRequestException("Ngày bắt đầu phải trước ngày kết thúc");
        }
        // Chặn khoảng quá dài: biểu đồ theo ngày sẽ không đọc được và truy vấn quét cả bảng.
        if (from.plusDays(MAX_RANGE_DAYS).isBefore(to)) {
            throw new BadRequestException("Khoảng thống kê tối đa là 1 năm");
        }

        // Nửa mở [from 00:00, to+1 00:00) — bao trọn cả ngày cuối kỳ mà không lấn sang hôm sau.
        OffsetDateTime start = from.atStartOfDay(SHOP_ZONE).toOffsetDateTime();
        OffsetDateTime end = to.plusDays(1).atStartOfDay(SHOP_ZONE).toOffsetDateTime();

        // ---- Tổng hợp cả kỳ ----
        List<Object[]> summaryRows = statsRepository.summary(start, end);
        Object[] summary = summaryRows.isEmpty() ? new Object[5] : summaryRows.get(0);

        BigDecimal revenue = decimal(summary[0]);
        BigDecimal cogs = decimal(summary[1]);
        long orderCount = number(summary[2]);
        long unitCount = number(summary[3]);
        BigDecimal discountTotal = decimal(summary[4]);

        BigDecimal grossProfit = revenue.subtract(cogs);

        // ---- Chi phí ngoài giá vốn ----
        BigDecimal salaryCost = salaryPaymentRepository.sumPaidBetween(
                periodKey(from), periodKey(to));
        BigDecimal purchaseCost = purchaseOrderRepository.sumReceivedBetween(start, end);

        BigDecimal netProfit = grossProfit.subtract(salaryCost);

        BigDecimal averageOrderValue = orderCount == 0
                ? BigDecimal.ZERO
                : revenue.divide(BigDecimal.valueOf(orderCount), 0, RoundingMode.HALF_UP);

        BigDecimal grossMargin = revenue.signum() == 0
                ? BigDecimal.ZERO
                : grossProfit.multiply(BigDecimal.valueOf(100))
                        .divide(revenue, 1, RoundingMode.HALF_UP);

        // ---- Chi tiết theo ngày / kênh / sản phẩm ----
        List<SalesStatsResponse.DailyPoint> daily = statsRepository.revenueByDay(start, end)
                .stream()
                .map(row -> {
                    BigDecimal dayRevenue = decimal(row[1]);
                    BigDecimal dayCogs = decimal(row[2]);
                    return new SalesStatsResponse.DailyPoint(
                            toLocalDate(row[0]),
                            dayRevenue,
                            dayCogs,
                            dayRevenue.subtract(dayCogs),
                            number(row[3])
                    );
                })
                .toList();

        List<SalesStatsResponse.ChannelPoint> byChannel = statsRepository.revenueByChannel(start, end)
                .stream()
                .map(row -> new SalesStatsResponse.ChannelPoint(
                        String.valueOf(row[0]),
                        number(row[1]),
                        decimal(row[2])
                ))
                .toList();

        List<SalesStatsResponse.TopProductPoint> topProducts =
                statsRepository.topProducts(start, end, TOP_PRODUCT_ROWS)
                        .stream()
                        .map(row -> new SalesStatsResponse.TopProductPoint(
                                String.valueOf(row[0]),
                                number(row[1]),
                                decimal(row[2]),
                                decimal(row[3])
                        ))
                        .toList();

        return new SalesStatsResponse(
                from, to,
                revenue, cogs, grossProfit, salaryCost, netProfit, purchaseCost,
                discountTotal, orderCount, unitCount, averageOrderValue, grossMargin,
                daily, byChannel, topProducts
        );
    }

    /**
     * Bảng lương lưu theo (năm, tháng) chứ không theo ngày, nên quy về số nguyên
     * {@code năm*100 + tháng} để so sánh khoảng. Hệ quả: chọn khoảng giữa tháng
     * vẫn tính trọn quỹ lương của tháng đó — lương không chia nhỏ theo ngày được.
     */
    private static int periodKey(LocalDate date) {
        return date.getYear() * 100 + date.getMonthValue();
    }

    private static LocalDate toLocalDate(Object value) {
        if (value instanceof java.sql.Date sqlDate) {
            return sqlDate.toLocalDate();
        }
        if (value instanceof LocalDate localDate) {
            return localDate;
        }
        return LocalDate.parse(String.valueOf(value));
    }

    private static BigDecimal decimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal bigDecimal) {
            return bigDecimal;
        }
        return new BigDecimal(String.valueOf(value));
    }

    private static long number(Object value) {
        return value == null ? 0L : ((Number) value).longValue();
    }
}
