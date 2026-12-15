package leti.coffeeroasteryerp.service;

import leti.coffeeroasteryerp.enums.Role;
import leti.coffeeroasteryerp.model.Catalog;
import leti.coffeeroasteryerp.storage.catalog.CatalogStorage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class CatalogService {
    private final CatalogStorage catalogStorage;

    @Autowired
    public CatalogService(final CatalogStorage catalogStorage) {
        this.catalogStorage = catalogStorage;
    }

    public Catalog getCatalog(final Role role) {
        if (role == Role.PRODUCTION_MANAGER) {
            return new Catalog(List.of(), catalogStorage.findItems());
        }
        return catalogStorage.findAll();
    }

    public void createCounterparty(final String name, final Catalog.PartyType partyType,
                                   final Catalog.CounterpartyKind kind) {
        catalogStorage.createCounterparty(name.strip(), partyType, kind);
        log.info("Создан контрагент");
    }

    public void updateCounterparty(final long id, final String name, final Catalog.PartyType partyType,
                                   final Catalog.CounterpartyKind kind) {
        catalogStorage.updateCounterparty(id, name.strip(), partyType, kind);
        log.info("Изменён контрагент №{}", id);
    }

    public void deleteCounterparty(final long id) {
        catalogStorage.deleteCounterparty(id);
        log.info("Удалён контрагент №{}", id);
    }

    public void createItem(final String name, final Catalog.ItemCategory category, final String unit) {
        catalogStorage.createItem(name.strip(), category, unit.strip());
        log.info("Создана позиция номенклатуры, категория {}", category);
    }

    public void updateItem(final long id, final String name, final Catalog.ItemCategory category, final String unit) {
        catalogStorage.updateItem(id, name.strip(), category, unit.strip());
        log.info("Изменена позиция номенклатуры №{}", id);
    }

    public void deleteItem(final long id) {
        catalogStorage.deleteItem(id);
        log.info("Удалена позиция номенклатуры №{}", id);
    }
}
