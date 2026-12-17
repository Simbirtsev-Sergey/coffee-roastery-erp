package leti.coffeeroasteryerp.storage.purchaseorder;

import leti.coffeeroasteryerp.dto.procurement.ApplicablePrice;
import leti.coffeeroasteryerp.dto.procurement.PurchaseOrderDto;
import leti.coffeeroasteryerp.dto.procurement.PurchaseOrderState;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public class PurchaseOrderDbStorage implements PurchaseOrderStorage {
    private static final String RECEIVABLE_STATUSES = "('SENT', 'PARTIALLY_RECEIVED')";
    private static final String SELECT_ORDER = """
        SELECT o.id, o.supplier_id, c.name AS supplier_name, (o.created_at AT TIME ZONE 'Europe/Moscow')::date AS order_date,
               o.planned_delivery_date, o.status,
               (
                   SELECT sum(round(quantity * unit_price, 3))
                   FROM purchase_order_line_prices
                   WHERE order_id = o.id
                   HAVING count(*) = count(unit_price)
               ) AS total_amount
        FROM purchase_orders o
        JOIN counterparties c ON c.id = o.supplier_id
        """;

    private static final String SELECT_LINES = """
        SELECT p.item_id, i.name, i.unit, p.quantity, p.unit_price, round(p.quantity * p.unit_price, 3) AS amount,
               coalesce(receipts.received_quantity, 0) AS received_quantity,
               p.quantity - coalesce(receipts.received_quantity, 0) AS remaining_quantity
        FROM purchase_order_line_prices p
        JOIN catalog_items i ON i.id = p.item_id
        LEFT JOIN (
            SELECT l.item_id, sum(l.quantity) AS received_quantity
            FROM purchase_receipt_lines l
            JOIN purchase_receipts r ON r.id = l.receipt_id
            WHERE l.order_id = ? AND r.status = 'POSTED'
            GROUP BY l.item_id
        ) receipts ON receipts.item_id = p.item_id
        WHERE p.order_id = ? ORDER BY p.item_id
        """;

    private static final String INSERT_ORDER = """
        INSERT INTO purchase_orders (supplier_id, planned_delivery_date, created_by)
        SELECT id, ?, ? FROM counterparties WHERE id = ? AND kind = 'SUPPLIER' FOR SHARE
        RETURNING id
        """;

    private static final String INSERT_LINE = """
        INSERT INTO purchase_order_lines (order_id, item_id, quantity)
        SELECT ?, id, ? FROM catalog_items WHERE id = ? AND category IN ('GREEN_COFFEE', 'PACKAGING') FOR SHARE
        """;

    private static final String UPDATE_ORDER = """
        UPDATE purchase_orders o
        SET supplier_id = c.id, planned_delivery_date = ?
        FROM (SELECT id FROM counterparties WHERE id = ? AND kind = 'SUPPLIER' FOR SHARE) c
        WHERE o.id = ?
        """;

    private static final RowMapper<PurchaseOrderDto> ORDER_MAPPER = (row, index) -> new PurchaseOrderDto(
            row.getLong("id"), row.getLong("supplier_id"), row.getString("supplier_name"),
            row.getObject("order_date", LocalDate.class), row.getObject("planned_delivery_date", LocalDate.class),
            row.getString("status"), decimal(row.getBigDecimal("total_amount"))
    );

    private final JdbcTemplate jdbc;

    public PurchaseOrderDbStorage(final JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Long> insert(final long supplierId, final LocalDate plannedDeliveryDate, final long createdBy) {
        return jdbc.queryForList(INSERT_ORDER, Long.class, plannedDeliveryDate, createdBy, supplierId)
                .stream().findFirst();
    }

    @Override
    public boolean insertLine(final long orderId, final long itemId, final BigDecimal quantity) {
        return jdbc.update(INSERT_LINE, orderId, quantity, itemId) == 1;
    }

    @Override
    public List<PurchaseOrderDto> findOrders(final int limit, final long offset) {
        return jdbc.query(SELECT_ORDER + " ORDER BY o.id DESC LIMIT ? OFFSET ?", ORDER_MAPPER, limit, offset);
    }

    @Override
    public long countOrders() {
        return jdbc.queryForObject("SELECT count(*) FROM purchase_orders", Long.class);
    }

    @Override
    public List<PurchaseOrderDto> findReceivableOrders(final int limit, final long offset) {
        return jdbc.query(SELECT_ORDER + " WHERE o.status IN " + RECEIVABLE_STATUSES + " ORDER BY o.id DESC LIMIT ? OFFSET ?",
                ORDER_MAPPER, limit, offset);
    }

    @Override
    public long countReceivableOrders() {
        return jdbc.queryForObject("SELECT count(*) FROM purchase_orders WHERE status IN " + RECEIVABLE_STATUSES, Long.class);
    }

    @Override
    public Optional<PurchaseOrderDto> findOrder(final long orderId) {
        return jdbc.query(SELECT_ORDER + " WHERE o.id = ?", ORDER_MAPPER, orderId).stream().findFirst();
    }

    @Override
    public List<PurchaseOrderDto.Line> findLines(final long orderId) {
        return jdbc.query(SELECT_LINES, (row, index) -> new PurchaseOrderDto.Line(
                row.getLong("item_id"), row.getString("name"), row.getString("unit"),
                decimal(row.getBigDecimal("quantity")), decimal(row.getBigDecimal("unit_price")),
                decimal(row.getBigDecimal("amount")), decimal(row.getBigDecimal("received_quantity")),
                decimal(row.getBigDecimal("remaining_quantity"))
        ), orderId, orderId);
    }

    @Override
    public Optional<PurchaseOrderState> findStateForUpdate(final long orderId) {
        return jdbc.query("SELECT status, planned_delivery_date FROM purchase_orders WHERE id = ? FOR UPDATE",
                (row, index) -> new PurchaseOrderState(row.getString("status"), row.getObject("planned_delivery_date", LocalDate.class)),
                orderId).stream().findFirst();
    }

    @Override
    public List<ApplicablePrice> findApplicablePrices(final long orderId) {
        return jdbc.query("""
                SELECT p.item_id, i.name, p.unit_price
                FROM purchase_order_line_prices p JOIN catalog_items i ON i.id = p.item_id
                WHERE p.order_id = ? ORDER BY p.item_id
                """, (row, index) -> new ApplicablePrice(
                row.getLong("item_id"), row.getString("name"), row.getBigDecimal("unit_price")
        ), orderId);
    }

    @Override
    public void fixPrices(final long orderId, final List<ApplicablePrice> prices) {
        jdbc.batchUpdate("UPDATE purchase_order_lines SET fixed_unit_price = ? WHERE order_id = ? AND item_id = ?",
                prices, prices.size(), (statement, price) -> {
                    statement.setBigDecimal(1, price.unitPrice());
                    statement.setLong(2, orderId);
                    statement.setLong(3, price.itemId());
                });
    }

    @Override
    public void markSent(final long orderId) {
        updateStatus(orderId, "SENT");
    }

    @Override
    public void updateStatus(final long orderId, final String status) {
        jdbc.update("UPDATE purchase_orders SET status = ? WHERE id = ?", status, orderId);
    }

    @Override
    public boolean updateHeader(final long orderId, final long supplierId, final LocalDate plannedDeliveryDate) {
        return jdbc.update(UPDATE_ORDER, plannedDeliveryDate, supplierId, orderId) == 1;
    }

    @Override
    public void deleteLines(final long orderId) {
        jdbc.update("DELETE FROM purchase_order_lines WHERE order_id = ?", orderId);
    }

    private static String decimal(final BigDecimal value) {
        return value == null ? null : value.stripTrailingZeros().toPlainString();
    }
}
