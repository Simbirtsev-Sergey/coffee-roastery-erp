package leti.coffeeroasteryerp.storage;

import leti.coffeeroasteryerp.dto.sales.SalesOrderDto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public class SalesOrderStorage {
    private static final String SELECT_ORDERS = """
        SELECT o.id, o.buyer_id, c.name AS buyer_name, (o.created_at AT TIME ZONE 'Europe/Moscow')::date AS order_date,
               o.status, totals.total_amount
        FROM sales_orders o JOIN counterparties c ON c.id = o.buyer_id
        CROSS JOIN LATERAL (
            SELECT CASE WHEN count(*) = count(unit_price) THEN sum(quantity * unit_price) END AS total_amount
            FROM sales_order_line_prices WHERE order_id = o.id
        ) totals
        """;

    private static final RowMapper<SalesOrderDto> ORDER_MAPPER = (row, index) -> new SalesOrderDto(
            row.getLong("id"), row.getLong("buyer_id"), row.getString("buyer_name"),
            row.getObject("order_date", LocalDate.class), row.getString("status"), decimal(row.getBigDecimal("total_amount"))
    );

    private final JdbcTemplate jdbc;

    public SalesOrderStorage(final JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Long> insertOrder(final long buyerId, final long createdBy) {
        return jdbc.queryForList("""
                INSERT INTO sales_orders (buyer_id, created_by)
                SELECT id, ? FROM counterparties WHERE id = ? AND kind = 'BUYER' FOR SHARE RETURNING id
                """, Long.class, createdBy, buyerId).stream().findFirst();
    }

    public boolean updateBuyer(final long orderId, final long buyerId) {
        return jdbc.update("""
                UPDATE sales_orders o SET buyer_id = c.id
                FROM (SELECT id FROM counterparties WHERE id = ? AND kind = 'BUYER' FOR SHARE) c
                WHERE o.id = ?
                """, buyerId, orderId) == 1;
    }

    public boolean insertLine(final long orderId, final long itemId, final BigDecimal quantity) {
        return jdbc.update("""
                INSERT INTO sales_order_lines (order_id, item_id, quantity)
                SELECT ?, id, ? FROM catalog_items WHERE id = ? AND category = 'FINISHED_GOODS' FOR SHARE
                """, orderId, quantity, itemId) == 1;
    }

    public void deleteLines(final long orderId) {
        jdbc.update("DELETE FROM sales_order_lines WHERE order_id = ?", orderId);
    }

    public Optional<String> findStatusForUpdate(final long orderId) {
        return jdbc.queryForList("SELECT status FROM sales_orders WHERE id = ? FOR UPDATE", String.class, orderId)
                .stream().findFirst();
    }

    public void updateStatus(final long orderId, final String status) {
        jdbc.update("UPDATE sales_orders SET status = ? WHERE id = ?", status, orderId);
    }

    public void markShipped(final long orderId) {
        jdbc.update("UPDATE sales_orders SET status = 'SHIPPED', shipped_at = now() WHERE id = ?", orderId);
    }

    public List<SalesOrderDto> findOrders(final int limit, final long offset) {
        return jdbc.query(SELECT_ORDERS + " ORDER BY o.id DESC LIMIT ? OFFSET ?", ORDER_MAPPER, limit, offset);
    }

    public long countOrders() {
        return jdbc.queryForObject("SELECT count(*) FROM sales_orders", Long.class);
    }

    public Optional<SalesOrderDto> findOrder(final long id) {
        return jdbc.query(SELECT_ORDERS + " WHERE o.id = ?", ORDER_MAPPER, id).stream().findFirst();
    }

    public List<PricedLine> findLines(final long id) {
        return jdbc.query("""
                SELECT p.item_id, i.name, p.quantity, p.unit_price
                FROM sales_order_line_prices p JOIN catalog_items i ON i.id = p.item_id
                WHERE p.order_id = ? ORDER BY p.item_id
                """, (row, index) -> new PricedLine(row.getLong("item_id"), row.getString("name"),
                row.getBigDecimal("quantity"), row.getBigDecimal("unit_price")), id);
    }

    public void fixPrices(final long orderId, final List<PricedLine> lines) {
        jdbc.batchUpdate("UPDATE sales_order_lines SET fixed_unit_price = ? WHERE order_id = ? AND item_id = ?",
                lines, lines.size(), (statement, line) -> {
                    statement.setBigDecimal(1, line.unitPrice());
                    statement.setLong(2, orderId);
                    statement.setLong(3, line.itemId());
                });
    }

    private static String decimal(final BigDecimal value) {
        return value == null ? null : value.stripTrailingZeros().toPlainString();
    }

    public record PricedLine(long itemId, String name, BigDecimal quantity, BigDecimal unitPrice) {
        public SalesOrderDto.Line toDto() {
            return new SalesOrderDto.Line(itemId, name, decimal(quantity), decimal(unitPrice),
                    unitPrice == null ? null : decimal(quantity.multiply(unitPrice)));
        }
    }
}
