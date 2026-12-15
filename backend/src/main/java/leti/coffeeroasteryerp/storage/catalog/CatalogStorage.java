package leti.coffeeroasteryerp.storage.catalog;

import leti.coffeeroasteryerp.model.Catalog;

import java.util.List;

public interface CatalogStorage {
    Catalog findAll();

    List<Catalog.Item> findItems();

    Catalog findPurchaseOptions();

    Catalog findSalesOptions();

    void createCounterparty(String name, Catalog.PartyType partyType, Catalog.CounterpartyKind kind);

    void updateCounterparty(long id, String name, Catalog.PartyType partyType, Catalog.CounterpartyKind kind);

    void deleteCounterparty(long id);

    void createItem(String name, Catalog.ItemCategory category, String unit);

    void updateItem(long id, String name, Catalog.ItemCategory category, String unit);

    void deleteItem(long id);
}
