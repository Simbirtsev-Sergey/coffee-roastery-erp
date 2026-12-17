package leti.coffeeroasteryerp.storage.warehouseoperation;

import leti.coffeeroasteryerp.dto.catalog.Catalog;
import leti.coffeeroasteryerp.dto.warehouse.StockBalance;
import leti.coffeeroasteryerp.dto.warehouse.WarehouseLot;
import leti.coffeeroasteryerp.enums.StockLocation;
import leti.coffeeroasteryerp.exception.ConflictException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

@Repository
public class WarehouseOperationDbStorage implements WarehouseOperationStorage {
    private final JdbcTemplate jdbc;

    public WarehouseOperationDbStorage(final JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean startOperation(final UUID operationId, final Kind kind, final String payload, final long postedBy) {
        int created = jdbc.update("""
                INSERT INTO warehouse_operations (id, kind, request_payload, posted_by)
                VALUES (?, ?, ?::jsonb, ?) ON CONFLICT (id) DO NOTHING
                """, operationId, kind.name(), payload, postedBy);
        if (created == 1) {
            return true;
        }

        boolean matches = Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM warehouse_operations WHERE id = ? AND kind = ? AND request_payload = ?::jsonb)
                """, Boolean.class, operationId, kind.name(), payload));
        if (!matches) {
            throw new ConflictException("Этот идентификатор уже использован для операции с другими данными");
        }
        return false;
    }

    @Override
    public long insertPurchaseReceipt(final long orderId, final UUID operationId) {
        return jdbc.queryForObject("""
                INSERT INTO purchase_receipts (order_id, status, operation_id) VALUES (?, 'POSTED', ?) RETURNING id
                """, Long.class, orderId, operationId);
    }

    @Override
    public Optional<Long> insertPurchasedLot(final long itemId, final String lotNumber, final LocalDate expiresOn) {
        return jdbc.queryForList("""
                INSERT INTO stock_lots (item_id, lot_number, expires_on, origin) VALUES (?, ?, ?, 'PURCHASE_RECEIPT')
                ON CONFLICT (item_id, lot_number) DO NOTHING RETURNING id
                """, Long.class, itemId, lotNumber, expiresOn).stream().findFirst();
    }

    @Override
    public void insertReceiptLine(final long receiptId, final long orderId, final long itemId,
                                  final long lotId, final BigDecimal quantity) {
        jdbc.update("""
                INSERT INTO purchase_receipt_lines (receipt_id, order_id, item_id, lot_id, quantity) VALUES (?, ?, ?, ?, ?)
                """, receiptId, orderId, itemId, lotId, quantity);
    }

    @Override
    public Optional<WarehouseLot> findLotForUpdate(final long lotId) {
        return jdbc.query("""
                SELECT l.lot_number, l.origin, l.item_id, i.category, i.unit FROM stock_lots l
                JOIN catalog_items i ON i.id = l.item_id WHERE l.id = ? FOR UPDATE OF l
                """, (row, index) -> new WarehouseLot(row.getString("lot_number"), row.getString("origin"),
                Catalog.ItemCategory.valueOf(row.getString("category")), row.getLong("item_id"), row.getString("unit")),
                lotId).stream().findFirst();
    }

    @Override
    public StockBalance findBalance(final long lotId, final StockLocation location) {
        return jdbc.queryForObject("""
                SELECT coalesce(b.quantity, 0) AS physical, coalesce(b.quantity, 0) - coalesce(r.quantity, 0) AS available
                FROM stock_lots l
                LEFT JOIN stock_balances b ON b.lot_id = l.id AND b.location = ?
                LEFT JOIN active_stock_reservations r ON r.lot_id = l.id AND r.location = ?
                WHERE l.id = ?
                """, (row, index) -> new StockBalance(row.getBigDecimal("physical"), row.getBigDecimal("available")),
                location.name(), location.name(), lotId);
    }

    @Override
    public boolean hasFinishedGoodsReceipt(final long lotId) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM stock_movements m JOIN warehouse_operations o ON o.id = m.operation_id
                               WHERE m.lot_id = ? AND m.location = 'FINISHED_GOODS_WAREHOUSE'
                                 AND o.kind = 'FINISHED_GOODS_RECEIPT')
                """, Boolean.class, lotId));
    }

    @Override
    public void addMovement(final UUID operationId, final long lotId, final StockLocation location,
                            final BigDecimal quantity) {
        jdbc.update("INSERT INTO stock_movements (operation_id, lot_id, location, quantity) VALUES (?, ?, ?, ?)",
                operationId, lotId, location.name(), quantity);
    }
}
