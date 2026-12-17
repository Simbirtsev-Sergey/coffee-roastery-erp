package leti.coffeeroasteryerp.storage.catalog;

import leti.coffeeroasteryerp.dto.catalog.Catalog;
import leti.coffeeroasteryerp.dto.catalog.Item;

import java.util.List;

public interface CatalogStorage {
    Catalog findAll();

    List<Item> findItems();

    Catalog findPurchaseOptions();

    Catalog findSalesOptions();

    void createCounterparty(String name, Catalog.PartyType partyType, Catalog.CounterpartyKind kind);

    void updateCounterparty(Long id, String name, Catalog.PartyType partyType, Catalog.CounterpartyKind kind);

    void deleteCounterparty(Long id);

    void createItem(String name, Catalog.ItemCategory category, String unit);

    void updateItem(Long id, String name, Catalog.ItemCategory category, String unit);

    void deleteItem(Long id);
}
