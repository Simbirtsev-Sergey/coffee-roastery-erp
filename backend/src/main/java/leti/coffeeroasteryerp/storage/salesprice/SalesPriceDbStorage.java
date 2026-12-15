package leti.coffeeroasteryerp.storage.salesprice;

import leti.coffeeroasteryerp.dto.sales.SalesPrice;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public class SalesPriceDbStorage implements SalesPriceStorage {
    private final JdbcTemplate jdbc;

    public SalesPriceDbStorage(final JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<SalesPrice> findAll() {
        return jdbc.query("""
                SELECT p.buyer_id, c.name AS buyer_name, p.item_id, i.name AS item_name, p.valid_from, p.unit_price
                FROM sales_prices p JOIN catalog_items i ON i.id = p.item_id
                LEFT JOIN counterparties c ON c.id = p.buyer_id
                ORDER BY p.valid_from DESC, i.name, p.item_id, c.name, p.buyer_id
                """, (row, index) -> new SalesPrice(
                row.getObject("buyer_id", Long.class), row.getString("buyer_name"), row.getLong("item_id"),
                row.getString("item_name"), row.getObject("valid_from", LocalDate.class),
                row.getBigDecimal("unit_price").stripTrailingZeros().toPlainString()
        ));
    }

    @Override
    public boolean save(final SalesPrice.Request request) {
        return jdbc.update("""
                INSERT INTO sales_prices (buyer_id, item_id, valid_from, unit_price)
                SELECT ?::bigint, i.id, ?, ? FROM catalog_items i
                WHERE i.id = ? AND i.category = 'FINISHED_GOODS' AND (
                    ?::bigint IS NULL OR EXISTS (SELECT 1 FROM counterparties WHERE id = ? AND kind = 'BUYER' FOR SHARE)
                ) FOR SHARE OF i
                ON CONFLICT (buyer_id, item_id, valid_from) DO UPDATE SET unit_price = EXCLUDED.unit_price
                """, request.buyerId(), request.validFrom(), request.unitPrice(), request.itemId(),
                request.buyerId(), request.buyerId()) == 1;
    }

    @Override
    public boolean delete(final Long buyerId, final long itemId, final LocalDate validFrom) {
        return jdbc.update("DELETE FROM sales_prices WHERE buyer_id IS NOT DISTINCT FROM ?::bigint AND item_id = ? AND valid_from = ?",
                buyerId, itemId, validFrom) == 1;
    }
}
