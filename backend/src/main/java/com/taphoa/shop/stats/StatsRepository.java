package com.taphoa.shop.stats;

import com.taphoa.shop.order.Order;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * Các truy vấn tổng hợp phục vụ trang thống kê.
 *
 * <p>Dùng SQL gốc thay vì JPQL vì cần gom nhóm theo NGÀY và cần LATERAL JOIN —
 * hai thứ JPQL không diễn đạt được gọn gàng.
 *
 * <p>Quy ước chung của mọi truy vấn ở đây:
 * <ul>
 *   <li>Bỏ qua đơn đã huỷ — không phát sinh doanh thu thật.</li>
 *   <li>Doanh thu = tiền hàng trừ khuyến mãi, KHÔNG tính phí vận chuyển, vì phí
 *       ship là tiền thu hộ bên giao hàng chứ không phải doanh thu bán hàng.</li>
 *   <li>Khoảng thời gian nửa mở {@code [from, to)} để không đếm trùng ngày ranh giới.</li>
 *   <li>Đổi sang giờ Việt Nam trước khi cắt ngày — cơ sở dữ liệu chạy theo giờ UTC,
 *       không đổi thì đơn đặt lúc 8 giờ tối sẽ bị tính sang ngày hôm sau.</li>
 * </ul>
 *
 * <p>Mọi phương thức trả về {@code Object[]} theo đúng thứ tự cột đã ghi trong
 * chú thích của từng truy vấn; {@code StatsService} là nơi duy nhất đọc chúng.
 */
public interface StatsRepository extends Repository<Order, Long> {

    /** Cột: 0 ngày, 1 doanh thu, 2 giá vốn, 3 số đơn. */
    @Query(value = """
            SELECT (o.created_at AT TIME ZONE 'Asia/Ho_Chi_Minh')::date AS day,
                   COALESCE(SUM(o.subtotal - o.discount_amount), 0)     AS revenue,
                   COALESCE(SUM(c.cogs), 0)                             AS cogs,
                   COUNT(*)                                             AS orders
              FROM orders o
              LEFT JOIN LATERAL (
                   SELECT SUM(oi.unit_cost * oi.quantity) AS cogs
                     FROM order_items oi
                    WHERE oi.order_id = o.id
              ) c ON true
             WHERE o.status <> 'CANCELLED'
               AND o.created_at >= :from
               AND o.created_at <  :to
             GROUP BY 1
             ORDER BY 1
            """, nativeQuery = true)
    List<Object[]> revenueByDay(@Param("from") OffsetDateTime from, @Param("to") OffsetDateTime to);

    /**
     * Tổng hợp cả kỳ. Cột: 0 doanh thu, 1 giá vốn, 2 số đơn, 3 số món, 4 tiền giảm giá.
     *
     * <p>LATERAL JOIN gom giá vốn của từng đơn TRƯỚC khi cộng dồn. Nếu join thẳng
     * {@code order_items} thì mỗi đơn bị nhân lên theo số dòng hàng, doanh thu sẽ
     * bị cộng lặp nhiều lần.
     */
    @Query(value = """
            SELECT COALESCE(SUM(o.subtotal - o.discount_amount), 0) AS revenue,
                   COALESCE(SUM(c.cogs), 0)                         AS cogs,
                   COUNT(*)                                         AS orders,
                   COALESCE(SUM(c.qty), 0)                          AS units,
                   COALESCE(SUM(o.discount_amount), 0)              AS discount
              FROM orders o
              LEFT JOIN LATERAL (
                   SELECT SUM(oi.unit_cost * oi.quantity) AS cogs,
                          SUM(oi.quantity)                AS qty
                     FROM order_items oi
                    WHERE oi.order_id = o.id
              ) c ON true
             WHERE o.status <> 'CANCELLED'
               AND o.created_at >= :from
               AND o.created_at <  :to
            """, nativeQuery = true)
    List<Object[]> summary(@Param("from") OffsetDateTime from, @Param("to") OffsetDateTime to);

    /** Cột: 0 kênh bán, 1 số đơn, 2 doanh thu. */
    @Query(value = """
            SELECT o.channel                                        AS channel,
                   COUNT(*)                                         AS orders,
                   COALESCE(SUM(o.subtotal - o.discount_amount), 0) AS revenue
              FROM orders o
             WHERE o.status <> 'CANCELLED'
               AND o.created_at >= :from
               AND o.created_at <  :to
             GROUP BY o.channel
             ORDER BY 3 DESC
            """, nativeQuery = true)
    List<Object[]> revenueByChannel(@Param("from") OffsetDateTime from, @Param("to") OffsetDateTime to);

    /**
     * Top sản phẩm bán chạy. Cột: 0 tên, 1 số lượng, 2 doanh thu, 3 lợi nhuận.
     *
     * <p>Doanh thu ở đây tính theo giá bán từng dòng hàng, CHƯA trừ khuyến mãi cấp
     * đơn — không có cách chia phần giảm giá của cả đơn về từng sản phẩm mà không
     * tự đặt ra một quy ước tuỳ tiện.
     */
    @Query(value = """
            SELECT oi.product_name                                 AS name,
                   SUM(oi.quantity)                                AS qty,
                   SUM(oi.line_total)                              AS revenue,
                   SUM(oi.line_total - oi.unit_cost * oi.quantity) AS profit
              FROM order_items oi
              JOIN orders o ON o.id = oi.order_id
             WHERE o.status <> 'CANCELLED'
               AND o.created_at >= :from
               AND o.created_at <  :to
             GROUP BY oi.product_name
             ORDER BY 3 DESC
             LIMIT :maxRows
            """, nativeQuery = true)
    List<Object[]> topProducts(
            @Param("from") OffsetDateTime from,
            @Param("to") OffsetDateTime to,
            @Param("maxRows") int maxRows
    );
}
