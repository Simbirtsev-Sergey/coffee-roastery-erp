package leti.coffeeroasteryerp.storage;

import leti.coffeeroasteryerp.exception.ConflictException;
import leti.coffeeroasteryerp.exception.NotFoundException;
import leti.coffeeroasteryerp.model.Catalog;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public class CatalogStorage {
    static final String SUPPLIER_CONDITION = "kind = 'SUPPLIER'";
    static final String PURCHASABLE_ITEM_CONDITION = "category IN ('GREEN_COFFEE', 'PACKAGING')";
    static final String BUYER_CONDITION = "kind = 'BUYER'";
    static final String FINISHED_GOODS_CONDITION = "category = 'FINISHED_GOODS'";

    private static final String COUNTERPARTIES = "SELECT id, name, party_type, kind FROM counterparties";
    private static final String ITEMS = "SELECT id, name, category, unit FROM catalog_items";

    private final JdbcTemplate jdbc;

    public CatalogStorage(final JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Catalog findAll() {
        return new Catalog(findCounterparties(COUNTERPARTIES), findItems(ITEMS));
    }

    public Catalog findPurchaseOptions() {
        return new Catalog(
                findCounterparties(COUNTERPARTIES + " WHERE " + SUPPLIER_CONDITION),
                findItems(ITEMS + " WHERE " + PURCHASABLE_ITEM_CONDITION)
        );
    }

    public Catalog findSalesOptions() {
        return new Catalog(
                findCounterparties(COUNTERPARTIES + " WHERE " + BUYER_CONDITION),
                findItems(ITEMS + " WHERE " + FINISHED_GOODS_CONDITION)
        );
    }

    public void createCounterparty(final String name, final Catalog.PartyType partyType,
                                   final Catalog.CounterpartyKind kind) {
        jdbc.update("INSERT INTO counterparties (name, party_type, kind) VALUES (?, ?, ?)",
                name, partyType.name(), kind.name());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void updateCounterparty(final long id, final String name, final Catalog.PartyType partyType,
                                   final Catalog.CounterpartyKind kind) {
        String oldKind = jdbc.queryForList("SELECT kind FROM counterparties WHERE id = ? FOR UPDATE", String.class, id)
                .stream().findFirst().orElseThrow(() -> new NotFoundException("Контрагент не найден"));
        if (!kind.name().equals(oldKind) && counterpartyIsUsed(id)) {
            throw new ConflictException("Вид контрагента уже используется в заказах или ценах");
        }
        jdbc.update("UPDATE counterparties SET name = ?, party_type = ?, kind = ? WHERE id = ?",
                name, partyType.name(), kind.name(), id);
    }

    public void deleteCounterparty(final long id) {
        try {
            if (jdbc.update("DELETE FROM counterparties WHERE id = ?", id) == 0) {
                throw new NotFoundException("Контрагент не найден");
            }
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictException("Контрагент используется в заказах или ценах");
        }
    }

    private boolean counterpartyIsUsed(final long id) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM purchase_orders WHERE supplier_id = ?
                    UNION ALL SELECT 1 FROM sales_orders WHERE buyer_id = ?
                    UNION ALL SELECT 1 FROM purchase_prices WHERE supplier_id = ?
                    UNION ALL SELECT 1 FROM sales_prices WHERE buyer_id = ?
                )
                """, Boolean.class, id, id, id, id));
    }

    public void createItem(final String name, final Catalog.ItemCategory category, final String unit) {
        jdbc.update("INSERT INTO catalog_items (name, category, unit) VALUES (?, ?, ?)", name, category.name(), unit);
    }

    private List<Catalog.Counterparty> findCounterparties(final String query) {
        return jdbc.query(query + " ORDER BY name, id", (row, index) -> new Catalog.Counterparty(
                row.getLong("id"), row.getString("name"), Catalog.PartyType.valueOf(row.getString("party_type")),
                Catalog.CounterpartyKind.valueOf(row.getString("kind"))
        ));
    }

    private List<Catalog.Item> findItems(final String query) {
        return jdbc.query(query + " ORDER BY name, id", (row, index) -> new Catalog.Item(
                row.getLong("id"), row.getString("name"), Catalog.ItemCategory.valueOf(row.getString("category")),
                row.getString("unit")
        ));
    }
}
