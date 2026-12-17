package leti.coffeeroasteryerp.service;

import leti.coffeeroasteryerp.dto.catalog.Catalog;
import leti.coffeeroasteryerp.dto.procurement.PurchasePriceDto;
import leti.coffeeroasteryerp.dto.procurement.PurchasePriceRequest;
import leti.coffeeroasteryerp.dto.sales.SalesPrice;
import leti.coffeeroasteryerp.enums.Role;
import leti.coffeeroasteryerp.exception.NotFoundException;
import leti.coffeeroasteryerp.storage.catalog.CatalogStorage;
import leti.coffeeroasteryerp.storage.purchaseprice.PurchasePriceStorage;
import leti.coffeeroasteryerp.storage.salesprice.SalesPriceStorage;
import lombok.extern.slf4j.Slf4j;
import org.apache.coyote.BadRequestException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@Service
public class CatalogService {
    private final CatalogStorage catalogStorage;
    private final PurchasePriceStorage purchasePriceStorage;
    private final SalesPriceStorage salesPriceStorage;

    @Autowired
    public CatalogService(final CatalogStorage catalogStorage, final PurchasePriceStorage purchasePriceStorage,
                          final SalesPriceStorage salesPriceStorage) {
        this.catalogStorage = catalogStorage;
        this.purchasePriceStorage = purchasePriceStorage;
        this.salesPriceStorage = salesPriceStorage;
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

    public List<PurchasePriceDto> getPurchasePrices() {
        return purchasePriceStorage.findAll();
    }

    public void savePurchasePrice(final PurchasePriceRequest request) throws BadRequestException {
        if (!purchasePriceStorage.save(request)) {
            throw new BadRequestException("Выберите поставщика и позицию зелёного кофе либо упаковки");
        }
    }

    public void deletePurchasePrice(final long supplierId, final long itemId, final LocalDate validFrom) {
        if (!purchasePriceStorage.delete(supplierId, itemId, validFrom)) {
            throw new NotFoundException("Закупочная цена не найдена");
        }
    }

    public List<SalesPrice> getSalesPrices() {
        return salesPriceStorage.findAll();
    }

    public void saveSalesPrice(final SalesPrice.Request request) throws BadRequestException {
        if (!salesPriceStorage.save(request)) {
            throw new BadRequestException("Выберите готовую продукцию и покупателя для индивидуальной цены");
        }
    }

    public void deleteSalesPrice(final Long buyerId, final long itemId, final LocalDate validFrom) {
        if (!salesPriceStorage.delete(buyerId, itemId, validFrom)) {
            throw new NotFoundException("Продажная цена не найдена");
        }
    }
}
