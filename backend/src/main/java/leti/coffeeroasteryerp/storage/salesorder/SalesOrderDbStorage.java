package leti.coffeeroasteryerp.storage.salesorder;

import leti.coffeeroasteryerp.dto.sales.PricedLine;
import leti.coffeeroasteryerp.dto.sales.SalesOrderDto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public class SalesOrderDbStorage implements SalesOrderStorage {
    private static final String SELECT_ORDERS = """
        SELECT o.id, o.buyer_id, c.name AS buyer_name, (o.created_at AT TIME ZONE 'Europe/Moscow')::date AS order_date,
               o.status,
               (
                   SELECT sum(quantity * unit_price)
                   FROM sales_order_line_prices
                   WHERE order_id = o.id
                   HAVING count(*) = count(unit_price)
               ) AS total_amount
        FROM sales_orders o
        JOIN counterparties c ON c.id = o.buyer_id
        """;

    private static final RowMapper<SalesOrderDto> ORDER_MAPPER = (row, index) -> new SalesOrderDto(
            row.getLong("id"), row.getLong("buyer_id"), row.getString("buyer_name"),
            row.getObject("order_date", LocalDate.class), row.getString("status"), decimal(row.getBigDecimal("total_amount"))
    );

    private final JdbcTemplate jdbc;

    public SalesOrderDbStorage(final JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Long> insertOrder(final long buyerId, final long createdBy) {
        return jdbc.queryForList("""
                INSERT INTO sales_orders (buyer_id, created_by)
                SELECT id, ? FROM counterparties WHERE id = ? AND kind = 'BUYER' FOR SHARE RETURNING id
                """, Long.class, createdBy, buyerId).stream().findFirst();
    }

    @Override
    public boolean updateBuyer(final long orderId, final long buyerId) {
        return jdbc.update("""
                UPDATE sales_orders o SET buyer_id = c.id
                FROM (SELECT id FROM counterparties WHERE id = ? AND kind = 'BUYER' FOR SHARE) c
                WHERE o.id = ?
                """, buyerId, orderId) == 1;
    }

    @Override
    public boolean insertLine(final long orderId, final long itemId, final BigDecimal quantity) {
        return jdbc.update("""
                INSERT INTO sales_order_lines (order_id, item_id, quantity)
                SELECT ?, id, ? FROM catalog_items WHERE id = ? AND category = 'FINISHED_GOODS' FOR SHARE
                """, orderId, quantity, itemId) == 1;
    }

    @Override
    public void deleteLines(final long orderId) {
        jdbc.update("DELETE FROM sales_order_lines WHERE order_id = ?", orderId);
    }

    @Override
    public Optional<String> findStatusForUpdate(final long orderId) {
        return jdbc.queryForList("SELECT status FROM sales_orders WHERE id = ? FOR UPDATE", String.class, orderId)
                .stream().findFirst();
    }

    @Override
    public void updateStatus(final long orderId, final String status) {
        jdbc.update("UPDATE sales_orders SET status = ? WHERE id = ?", status, orderId);
    }

    @Override
    public void markShipped(final long orderId) {
        jdbc.update("UPDATE sales_orders SET status = 'SHIPPED', shipped_at = now() WHERE id = ?", orderId);
    }

    @Override
    public List<SalesOrderDto> findOrders(final int limit, final long offset) {
        return jdbc.query(SELECT_ORDERS + " ORDER BY o.id DESC LIMIT ? OFFSET ?", ORDER_MAPPER, limit, offset);
    }

    @Override
    public long countOrders() {
        return jdbc.queryForObject("SELECT count(*) FROM sales_orders", Long.class);
    }

    @Override
    public Optional<SalesOrderDto> findOrder(final long id) {
        return jdbc.query(SELECT_ORDERS + " WHERE o.id = ?", ORDER_MAPPER, id).stream().findFirst();
    }

    @Override
    public List<PricedLine> findLines(final long id) {
        return jdbc.query("""
                SELECT p.item_id, i.name, p.quantity, p.unit_price
                FROM sales_order_line_prices p JOIN catalog_items i ON i.id = p.item_id
                WHERE p.order_id = ? ORDER BY p.item_id
                """, (row, index) -> new PricedLine(row.getLong("item_id"), row.getString("name"),
                row.getBigDecimal("quantity"), row.getBigDecimal("unit_price")), id);
    }

    @Override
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
}
