package leti.coffeeroasteryerp.storage.stockbalance;

import leti.coffeeroasteryerp.dto.catalog.Catalog;
import leti.coffeeroasteryerp.dto.warehouse.StockBalanceDto;
import leti.coffeeroasteryerp.enums.StockLocation;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Repository
public class StockBalanceDbStorage implements StockBalanceStorage {
    private static final int PAGE_SIZE = 20;

    private static final String SELECT_BALANCES = """
        SELECT l.id AS lot_id, l.lot_number, l.expires_on, l.origin, i.id AS item_id, i.name, i.category, i.unit, b.quantity,
               b.quantity - coalesce(r.quantity, 0) AS available_quantity
        FROM stock_balances b
        JOIN stock_lots l ON l.id = b.lot_id
        JOIN catalog_items i ON i.id = l.item_id
        LEFT JOIN active_stock_reservations r ON r.lot_id = b.lot_id AND r.location = b.location
        WHERE b.location = ?
        ORDER BY i.name, l.lot_number, l.id
        LIMIT ? OFFSET ?
        """;

    private final JdbcTemplate jdbc;

    public StockBalanceDbStorage(final JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    @Override
    public StockBalanceDto.Page findBalances(final StockLocation location, final int page) {
        long offset = (page - 1L) * PAGE_SIZE;
        List<StockBalanceDto> balances = jdbc.query(SELECT_BALANCES, (row, index) -> new StockBalanceDto(
                row.getLong("lot_id"), row.getString("lot_number"), row.getLong("item_id"), row.getString("name"),
                Catalog.ItemCategory.valueOf(row.getString("category")), row.getString("unit"),
                row.getObject("expires_on", LocalDate.class), row.getString("origin"),
                row.getBigDecimal("quantity").stripTrailingZeros().toPlainString(),
                row.getBigDecimal("available_quantity").stripTrailingZeros().toPlainString()
        ), location.name(), PAGE_SIZE, offset);
        long total = jdbc.queryForObject("SELECT count(*) FROM stock_balances WHERE location = ?", Long.class, location.name());
        return new StockBalanceDto.Page(balances, total, PAGE_SIZE);
    }
}
