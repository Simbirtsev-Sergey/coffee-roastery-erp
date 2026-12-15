package leti.coffeeroasteryerp.storage.purchaseprice;

import leti.coffeeroasteryerp.storage.catalog.CatalogDbStorage;
import leti.coffeeroasteryerp.dto.procurement.PurchasePriceDto;
import leti.coffeeroasteryerp.dto.procurement.PurchasePriceRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public class PurchasePriceDbStorage implements PurchasePriceStorage {
    private static final String UPSERT_PRICE = """
        INSERT INTO purchase_prices (supplier_id, item_id, valid_from, unit_price)
        SELECT c.id, i.id, ?, ?
        FROM counterparties c CROSS JOIN catalog_items i
        WHERE c.id = ? AND i.id = ? AND %s AND %s FOR SHARE OF c, i
        ON CONFLICT (supplier_id, item_id, valid_from) DO UPDATE SET unit_price = EXCLUDED.unit_price
        """.formatted(CatalogDbStorage.SUPPLIER_CONDITION, CatalogDbStorage.PURCHASABLE_ITEM_CONDITION);

    private static final String SELECT_PRICES = """
        SELECT p.supplier_id, c.name AS supplier_name, p.item_id, i.name AS item_name, p.valid_from, p.unit_price
        FROM purchase_prices p
        JOIN counterparties c ON c.id = p.supplier_id
        JOIN catalog_items i ON i.id = p.item_id
        ORDER BY p.valid_from DESC, c.name, i.name, p.supplier_id, p.item_id
        """;

    private final JdbcTemplate jdbc;

    public PurchasePriceDbStorage(final JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<PurchasePriceDto> findAll() {
        return jdbc.query(SELECT_PRICES, (row, index) -> new PurchasePriceDto(
                row.getLong("supplier_id"), row.getString("supplier_name"), row.getLong("item_id"),
                row.getString("item_name"), row.getObject("valid_from", LocalDate.class),
                row.getBigDecimal("unit_price").stripTrailingZeros().toPlainString()
        ));
    }

    @Override
    public boolean save(final PurchasePriceRequest request) {
        return jdbc.update(UPSERT_PRICE, request.validFrom(), request.unitPrice(), request.supplierId(), request.itemId()) == 1;
    }

    @Override
    public boolean delete(final long supplierId, final long itemId, final LocalDate validFrom) {
        return jdbc.update("DELETE FROM purchase_prices WHERE supplier_id = ? AND item_id = ? AND valid_from = ?",
                supplierId, itemId, validFrom) == 1;
    }
}
