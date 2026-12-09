package leti.coffeeroasteryerp.storage;

import leti.coffeeroasteryerp.dto.procurement.PurchaseOrderDto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public class PurchaseOrderStorage {
    private static final String SELECT_ORDER = """
        SELECT o.id, o.supplier_id, c.name AS supplier_name, o.planned_delivery_date, o.status
        FROM purchase_orders o JOIN counterparties c ON c.id = o.supplier_id
        """;

    private static final String INSERT_ORDER = """
        INSERT INTO purchase_orders (supplier_id, planned_delivery_date, created_by)
        SELECT id, ?, ? FROM counterparties WHERE id = ? AND %s
        RETURNING id
        """.formatted(CatalogStorage.SUPPLIER_CONDITION);

    private static final String INSERT_LINE = """
        INSERT INTO purchase_order_lines (order_id, item_id, quantity)
        SELECT ?, id, ? FROM catalog_items WHERE id = ? AND %s
        """.formatted(CatalogStorage.PURCHASABLE_ITEM_CONDITION);

    private static final String UPDATE_ORDER = """
        UPDATE purchase_orders o
        SET supplier_id = c.id, planned_delivery_date = ?
        FROM counterparties c
        WHERE o.id = ? AND c.id = ? AND %s
        """.formatted(CatalogStorage.SUPPLIER_CONDITION);

    private static final RowMapper<PurchaseOrderDto> ORDER_MAPPER = (row, index) -> new PurchaseOrderDto(
            row.getLong("id"), row.getLong("supplier_id"), row.getString("supplier_name"),
            row.getObject("planned_delivery_date", LocalDate.class), row.getString("status")
    );

    private final JdbcTemplate jdbc;

    public PurchaseOrderStorage(final JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Long> insert(final long supplierId, final LocalDate plannedDeliveryDate, final long createdBy) {
        return jdbc.queryForList(INSERT_ORDER, Long.class, plannedDeliveryDate, createdBy, supplierId)
                .stream().findFirst();
    }

    public boolean insertLine(final long orderId, final long itemId, final BigDecimal quantity) {
        return jdbc.update(INSERT_LINE, orderId, quantity, itemId) == 1;
    }

    public List<PurchaseOrderDto> findOrders(final int limit, final long offset) {
        return jdbc.query(SELECT_ORDER + " ORDER BY o.id DESC LIMIT ? OFFSET ?", ORDER_MAPPER, limit, offset);
    }

    public long countOrders() {
        return jdbc.queryForObject("SELECT count(*) FROM purchase_orders", Long.class);
    }

    public Optional<PurchaseOrderDto> findOrder(final long orderId) {
        return jdbc.query(SELECT_ORDER + " WHERE o.id = ?", ORDER_MAPPER, orderId).stream().findFirst();
    }

    public List<PurchaseOrderDto.Line> findLines(final long orderId) {
        return jdbc.query(
                "SELECT item_id, quantity FROM purchase_order_lines WHERE order_id = ? ORDER BY item_id",
                (row, index) -> new PurchaseOrderDto.Line(
                        row.getLong("item_id"), row.getBigDecimal("quantity").stripTrailingZeros().toPlainString()
                ), orderId
        );
    }

    public Optional<String> findStatusForUpdate(final long orderId) {
        return jdbc.queryForList("SELECT status FROM purchase_orders WHERE id = ? FOR UPDATE", String.class, orderId)
                .stream().findFirst();
    }

    public boolean updateHeader(final long orderId, final long supplierId, final LocalDate plannedDeliveryDate) {
        return jdbc.update(UPDATE_ORDER, plannedDeliveryDate, orderId, supplierId) == 1;
    }

    public void deleteLines(final long orderId) {
        jdbc.update("DELETE FROM purchase_order_lines WHERE order_id = ?", orderId);
    }
}
