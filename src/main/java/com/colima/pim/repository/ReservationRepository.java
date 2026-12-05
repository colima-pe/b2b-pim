package com.colima.pim.repository;

import com.colima.pim.model.Reservation;
import com.colima.pim.model.SellableProduct;
import com.colima.pim.model.enums.ReservationStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public class ReservationRepository {

    private final JdbcClient jdbc;

    public ReservationRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    // False when the order already has a reservation
    public boolean create(String orderId, Long siteId, ReservationStatus status) {
        return jdbc.sql("""
                        INSERT INTO stock_reservation (order_id, site_id, status) VALUES (?, ?, ?)
                        ON CONFLICT (order_id) DO NOTHING
                        """)
                .params(orderId, siteId, status.name())
                .update() == 1;
    }

    // Locks the row until the transaction ends
    public Optional<ReservationStatus> lockStatus(String orderId) {
        return jdbc.sql("SELECT status FROM stock_reservation WHERE order_id = ? FOR UPDATE")
                .param(orderId)
                .query(String.class)
                .optional()
                .map(ReservationStatus::valueOf);
    }

    public void updateStatus(String orderId, ReservationStatus status) {
        jdbc.sql("UPDATE stock_reservation SET status = ? WHERE order_id = ?")
                .params(status.name(), orderId)
                .update();
    }

    public Optional<SellableProduct> findSellable(long productId) {
        return jdbc.sql("""
                        SELECT p.price, p.min_quantity FROM product p JOIN brand b ON b.id = p.brand_id
                        WHERE p.id = ? AND p.active AND b.active
                        """)
                .param(productId)
                .query((rs, row) -> new SellableProduct(rs.getBigDecimal("price"), rs.getInt("min_quantity")))
                .optional();
    }

    public boolean isOffered(long siteId, long productId) {
        return jdbc.sql("SELECT count(*) FROM site_stock WHERE site_id = ? AND product_id = ?")
                .params(siteId, productId)
                .query(Long.class)
                .single() == 1;
    }

    // The condition in the update prevents overselling under concurrency
    public boolean takeStock(long siteId, long productId, int quantity) {
        return jdbc.sql("""
                        UPDATE site_stock SET stock = stock - :quantity
                        WHERE site_id = :siteId AND product_id = :productId AND stock >= :quantity
                        """)
                .param("quantity", quantity)
                .param("siteId", siteId)
                .param("productId", productId)
                .update() == 1;
    }

    public void addLine(String orderId, long productId, int quantity, BigDecimal unitPrice) {
        jdbc.sql("INSERT INTO reservation_line (order_id, product_id, quantity, unit_price) VALUES (?, ?, ?, ?)")
                .params(orderId, productId, quantity, unitPrice)
                .update();
    }

    public void returnStock(String orderId) {
        jdbc.sql("""
                        UPDATE site_stock ss SET stock = ss.stock + l.quantity
                        FROM reservation_line l JOIN stock_reservation r ON r.order_id = l.order_id
                        WHERE r.order_id = ? AND ss.site_id = r.site_id AND ss.product_id = l.product_id
                        """)
                .param(orderId)
                .update();
    }

    public List<Reservation.Line> findLines(String orderId) {
        return jdbc.sql("""
                        SELECT l.product_id, p.sku, p.name, l.quantity, l.unit_price
                        FROM reservation_line l JOIN product p ON p.id = l.product_id
                        WHERE l.order_id = ? ORDER BY l.product_id
                        """)
                .param(orderId)
                .query((rs, row) -> new Reservation.Line(rs.getLong("product_id"), rs.getString("sku"),
                        rs.getString("name"), rs.getInt("quantity"), rs.getBigDecimal("unit_price")))
                .list();
    }
}
