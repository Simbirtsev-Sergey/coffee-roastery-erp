package leti.coffeeroasteryerp.storage.catalog;

import leti.coffeeroasteryerp.dto.catalog.Catalog;
import leti.coffeeroasteryerp.dto.catalog.Counterparty;
import leti.coffeeroasteryerp.dto.catalog.Item;
import leti.coffeeroasteryerp.exception.ConflictException;
import leti.coffeeroasteryerp.exception.NotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public class CatalogDbStorage implements CatalogStorage {
    public static final String SUPPLIER_CONDITION = "kind = 'SUPPLIER'";
    public static final String PURCHASABLE_ITEM_CONDITION = "category IN ('GREEN_COFFEE', 'PACKAGING')";
    static final String BUYER_CONDITION = "kind = 'BUYER'";
    static final String FINISHED_GOODS_CONDITION = "category = 'FINISHED_GOODS'";

    private static final String COUNTERPARTIES = "SELECT id, name, party_type, kind FROM counterparties";
    private static final String ITEMS = "SELECT id, name, category, unit FROM catalog_items";

    private final JdbcTemplate jdbc;

    @Autowired
    public CatalogDbStorage(final JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Catalog findAll() {
        return new Catalog(findCounterparties(COUNTERPARTIES), findItems(ITEMS));
    }

    @Override
    public List<Item> findItems() {
        return findItems(ITEMS);
    }

    @Override
    public Catalog findPurchaseOptions() {
        return new Catalog(
                findCounterparties(COUNTERPARTIES + " WHERE " + SUPPLIER_CONDITION),
                findItems(ITEMS + " WHERE " + PURCHASABLE_ITEM_CONDITION)
        );
    }

    @Override
    public Catalog findSalesOptions() {
        return new Catalog(
                findCounterparties(COUNTERPARTIES + " WHERE " + BUYER_CONDITION),
                findItems(ITEMS + " WHERE " + FINISHED_GOODS_CONDITION)
        );
    }

    @Override
    public void createCounterparty(final String name, final Catalog.PartyType partyType,
                                   final Catalog.CounterpartyKind kind) {
        jdbc.update("INSERT INTO counterparties (name, party_type, kind) VALUES (?, ?, ?)",
                name, partyType.name(), kind.name());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void updateCounterparty(final Long id, final String name, final Catalog.PartyType partyType,
                                   final Catalog.CounterpartyKind kind) {
        String oldKind = jdbc.queryForList("SELECT kind FROM counterparties WHERE id = ? FOR UPDATE", String.class, id)
                .stream().findFirst().orElseThrow(() -> new NotFoundException("Контрагент не найден"));
        if (!kind.name().equals(oldKind) && counterpartyIsUsed(id)) {
            throw new ConflictException("Вид контрагента уже используется в заказах или ценах");
        }
        jdbc.update("UPDATE counterparties SET name = ?, party_type = ?, kind = ? WHERE id = ?",
                name, partyType.name(), kind.name(), id);
    }

    @Override
    public void deleteCounterparty(final Long id) {
        try {
            if (jdbc.update("DELETE FROM counterparties WHERE id = ?", id) == 0) {
                throw new NotFoundException("Контрагент не найден");
            }
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictException("Контрагент используется в заказах или ценах");
        }
    }

    private boolean counterpartyIsUsed(final Long id) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM purchase_orders WHERE supplier_id = ?
                    UNION ALL SELECT 1 FROM sales_orders WHERE buyer_id = ?
                    UNION ALL SELECT 1 FROM purchase_prices WHERE supplier_id = ?
                    UNION ALL SELECT 1 FROM sales_prices WHERE buyer_id = ?
                )
                """, Boolean.class, id, id, id, id));
    }

    @Override
    public void createItem(final String name, final Catalog.ItemCategory category, final String unit) {
        jdbc.update("INSERT INTO catalog_items (name, category, unit) VALUES (?, ?, ?)", name, category.name(), unit);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void updateItem(final Long id, final String name, final Catalog.ItemCategory category, final String unit) {
        Item item = jdbc.query(ITEMS + " WHERE id = ? FOR UPDATE", (row, index) -> new Item(
                row.getLong("id"), row.getString("name"), Catalog.ItemCategory.valueOf(row.getString("category")),
                row.getString("unit")
        ), id).stream().findFirst().orElseThrow(() -> new NotFoundException("Позиция номенклатуры не найдена"));
        if ((item.category() != category || !item.unit().equals(unit)) && itemIsUsed(id)) {
            throw new ConflictException("Категория или единица измерения уже используются в ценах, партиях, заказах или спецификациях");
        }
        jdbc.update("UPDATE catalog_items SET name = ?, category = ?, unit = ? WHERE id = ?", name, category.name(), unit, id);
    }

    @Override
    public void deleteItem(final Long id) {
        try {
            if (jdbc.update("DELETE FROM catalog_items WHERE id = ?", id) == 0) {
                throw new NotFoundException("Позиция номенклатуры не найдена");
            }
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictException("Позиция номенклатуры используется в ценах, партиях, заказах или спецификациях");
        }
    }

    private boolean itemIsUsed(final Long id) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM purchase_order_lines WHERE item_id = ?
                    UNION ALL SELECT 1 FROM sales_order_lines WHERE item_id = ?
                    UNION ALL SELECT 1 FROM purchase_prices WHERE item_id = ?
                    UNION ALL SELECT 1 FROM sales_prices WHERE item_id = ?
                    UNION ALL SELECT 1 FROM stock_lots WHERE item_id = ?
                    UNION ALL SELECT 1 FROM packaging_specifications WHERE finished_item_id = ? OR roasted_coffee_id = ?
                    UNION ALL SELECT 1 FROM packaging_spec_materials WHERE item_id = ?
                    UNION ALL SELECT 1 FROM packaging_tasks WHERE finished_item_id = ?
                    UNION ALL SELECT 1 FROM packaging_task_requirements WHERE item_id = ?
                )
                """, Boolean.class, id, id, id, id, id, id, id, id, id, id));
    }

    // Загружаем список контрагентов из базы
    private List<Counterparty> findCounterparties(final String query) {
        return jdbc.query(query + " ORDER BY name, id", (row, index) -> new Counterparty(
                row.getLong("id"), row.getString("name"), Catalog.PartyType.valueOf(row.getString("party_type")),
                Catalog.CounterpartyKind.valueOf(row.getString("kind"))
        ));
    }

    private List<Item> findItems(final String query) {
        return jdbc.query(query + " ORDER BY name, id", (row, index) -> new Item(
                row.getLong("id"), row.getString("name"), Catalog.ItemCategory.valueOf(row.getString("category")),
                row.getString("unit")
        ));
    }
}
