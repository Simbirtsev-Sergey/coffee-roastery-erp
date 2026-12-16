package leti.coffeeroasteryerp.storage.salesstock;

import leti.coffeeroasteryerp.dto.sales.ReservedLot;
import leti.coffeeroasteryerp.dto.sales.SalesLot;
import leti.coffeeroasteryerp.dto.sales.SalesOrderDto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Repository
public class SalesStockDbStorage implements SalesStockStorage {
    private final JdbcTemplate jdbc;

    public SalesStockDbStorage(final JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<SalesLot> lockEligibleLots(final long orderId, final LocalDate date) {
        return jdbc.query("""
                SELECT l.id, l.item_id, l.expires_on
                FROM stock_lots l JOIN sales_order_lines ol ON ol.item_id = l.item_id
                WHERE ol.order_id = ? AND l.expires_on >= ? AND EXISTS (
                    SELECT 1 FROM stock_balances b
                    WHERE b.lot_id = l.id AND b.location = 'FINISHED_GOODS_WAREHOUSE' AND b.quantity > 0
                )
                ORDER BY l.id FOR UPDATE OF l
                """, (row, index) -> new SalesLot(row.getLong("id"), row.getLong("item_id"),
                row.getObject("expires_on", LocalDate.class)), orderId, date);
    }

    @Override
    public void reserve(final long orderId, final long lotId, final BigDecimal quantity) {
        jdbc.update("""
                INSERT INTO stock_reservations (sales_order_id, lot_id, location, quantity)
                VALUES (?, ?, 'FINISHED_GOODS_WAREHOUSE', ?)
                """, orderId, lotId, quantity);
    }

    @Override
    public List<ReservedLot> lockReservedLots(final long orderId) {
        return jdbc.query("""
                SELECT l.id, l.item_id, l.lot_number, l.expires_on, r.quantity
                FROM stock_reservations r JOIN stock_lots l ON l.id = r.lot_id
                WHERE r.sales_order_id = ? AND r.released_at IS NULL AND r.location = 'FINISHED_GOODS_WAREHOUSE'
                ORDER BY l.id FOR UPDATE OF l
                """, (row, index) -> new ReservedLot(row.getLong("id"), row.getLong("item_id"),
                row.getString("lot_number"), row.getObject("expires_on", LocalDate.class), row.getBigDecimal("quantity")), orderId);
    }

    @Override
    public List<SalesOrderDto.Reservation> findReservations(final long orderId) {
        return jdbc.query("""
                SELECT l.id, l.lot_number, l.expires_on, i.name, r.quantity, (r.released_at IS NULL) AS active
                FROM stock_reservations r JOIN stock_lots l ON l.id = r.lot_id
                JOIN catalog_items i ON i.id = l.item_id
                WHERE r.sales_order_id = ? ORDER BY l.expires_on, l.id
                """, (row, index) -> new SalesOrderDto.Reservation(row.getLong("id"), row.getString("lot_number"),
                row.getString("name"), row.getObject("expires_on", LocalDate.class),
                row.getBigDecimal("quantity").stripTrailingZeros().toPlainString(), row.getBoolean("active")), orderId);
    }

    @Override
    public void release(final long orderId) {
        jdbc.update("UPDATE stock_reservations SET released_at = now() WHERE sales_order_id = ? AND released_at IS NULL", orderId);
    }

    @Override
    public void writeShipmentMovement(final long orderId, final ReservedLot lot) {
        jdbc.update("""
                INSERT INTO stock_movements (sales_order_id, lot_id, location, quantity)
                VALUES (?, ?, 'FINISHED_GOODS_WAREHOUSE', ?)
                """, orderId, lot.id(), lot.quantity().negate());
    }
}
