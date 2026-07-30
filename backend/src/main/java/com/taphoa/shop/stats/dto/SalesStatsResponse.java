package com.taphoa.shop.stats.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Toàn bộ số liệu của trang thống kê, gộp trong một lần gọi để trang không phải
 * chờ nhiều request nối tiếp nhau.
 *
 * @param revenue      doanh thu thuần (tiền hàng trừ khuyến mãi, chưa tính phí ship)
 * @param cogs         tổng giá vốn hàng đã bán
 * @param grossProfit  lợi nhuận gộp = doanh thu − giá vốn
 * @param salaryCost   quỹ lương ĐÃ CHI trong kỳ
 * @param netProfit    lợi nhuận ròng = lợi nhuận gộp − quỹ lương
 * @param purchaseCost tiền hàng đã nhập trong kỳ (thông tin dòng tiền, KHÔNG trừ
 *                     vào lợi nhuận — hàng nhập về còn nằm trong kho, chỉ thành
 *                     chi phí khi được bán ra)
 */
public record SalesStatsResponse(
        LocalDate fromDate,
        LocalDate toDate,

        BigDecimal revenue,
        BigDecimal cogs,
        BigDecimal grossProfit,
        BigDecimal salaryCost,
        BigDecimal netProfit,
        BigDecimal purchaseCost,

        BigDecimal discountTotal,
        long orderCount,
        long unitCount,
        BigDecimal averageOrderValue,
        /** Tỷ suất lợi nhuận gộp trên doanh thu, tính theo phần trăm. */
        BigDecimal grossMarginPercent,

        List<DailyPoint> daily,
        List<ChannelPoint> byChannel,
        List<TopProductPoint> topProducts
) {
    public record DailyPoint(LocalDate date, BigDecimal revenue, BigDecimal cogs,
                             BigDecimal profit, long orderCount) {
    }

    public record ChannelPoint(String channel, long orderCount, BigDecimal revenue) {
    }

    public record TopProductPoint(String productName, long quantity, BigDecimal revenue,
                                  BigDecimal profit) {
    }
}
