package leti.coffeeroasteryerp.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import leti.coffeeroasteryerp.dto.procurement.PurchasePriceDto;
import leti.coffeeroasteryerp.dto.procurement.PurchasePriceRequest;
import leti.coffeeroasteryerp.dto.sales.SalesPrice;
import leti.coffeeroasteryerp.enums.Role;
import leti.coffeeroasteryerp.exception.NotFoundException;
import leti.coffeeroasteryerp.model.Catalog;
import leti.coffeeroasteryerp.service.CatalogService;
import leti.coffeeroasteryerp.storage.purchaseprice.PurchasePriceStorage;
import leti.coffeeroasteryerp.storage.salesprice.SalesPriceStorage;
import org.apache.coyote.BadRequestException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/catalogs")
public class CatalogController {
    private final CatalogService catalogService;
    private final PurchasePriceStorage priceStorage;
    private final SalesPriceStorage salesPriceStorage;

    @Autowired
    public CatalogController(final CatalogService catalogService, final PurchasePriceStorage priceStorage,
                             final SalesPriceStorage salesPriceStorage) {
        this.catalogService = catalogService;
        this.priceStorage = priceStorage;
        this.salesPriceStorage = salesPriceStorage;
    }

    @GetMapping
    public Catalog getCatalog(@AuthenticationPrincipal final Jwt jwt) {
        return catalogService.getCatalog(Role.valueOf(jwt.getClaimAsString("role")));
    }

    @PostMapping("/counterparties")
    @ResponseStatus(HttpStatus.CREATED)
    public void createCounterparty(@Valid @RequestBody final NewCounterparty request) {
        catalogService.createCounterparty(request.name(), request.partyType(), request.kind());
    }

    @PutMapping("/counterparties/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateCounterparty(@PathVariable("id") final long id, @Valid @RequestBody final NewCounterparty request) {
        catalogService.updateCounterparty(id, request.name(), request.partyType(), request.kind());
    }

    @DeleteMapping("/counterparties/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCounterparty(@PathVariable("id") final long id) {
        catalogService.deleteCounterparty(id);
    }

    @PostMapping("/items")
    @ResponseStatus(HttpStatus.CREATED)
    public void createItem(@Valid @RequestBody final NewItem request) {
        catalogService.createItem(request.name(), request.category(), request.unit());
    }

    @PutMapping("/items/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateItem(@PathVariable("id") final long id, @Valid @RequestBody final NewItem request) {
        catalogService.updateItem(id, request.name(), request.category(), request.unit());
    }

    @DeleteMapping("/items/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteItem(@PathVariable("id") final long id) {
        catalogService.deleteItem(id);
    }

    @GetMapping("/purchase-prices")
    public List<PurchasePriceDto> getPurchasePrices() {
        return priceStorage.findAll();
    }

    @PutMapping("/purchase-prices")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void savePurchasePrice(@Valid @RequestBody final PurchasePriceRequest request) throws BadRequestException {
        if (!priceStorage.save(request)) {
            throw new BadRequestException("Выберите поставщика и позицию зелёного кофе либо упаковки");
        }
    }

    @DeleteMapping("/purchase-prices")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePurchasePrice(@RequestParam final long supplierId, @RequestParam final long itemId,
                                    @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) final LocalDate validFrom) {
        if (!priceStorage.delete(supplierId, itemId, validFrom)) {
            throw new NotFoundException("Закупочная цена не найдена");
        }
    }

    @GetMapping("/sales-prices")
    public List<SalesPrice> getSalesPrices() {
        return salesPriceStorage.findAll();
    }

    @PutMapping("/sales-prices")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void saveSalesPrice(@Valid @RequestBody final SalesPrice.Request request) throws BadRequestException {
        if (!salesPriceStorage.save(request)) {
            throw new BadRequestException("Выберите готовую продукцию и покупателя для индивидуальной цены");
        }
    }

    @DeleteMapping("/sales-prices")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSalesPrice(@RequestParam(required = false) final Long buyerId, @RequestParam final long itemId,
                                 @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) final LocalDate validFrom) {
        if (!salesPriceStorage.delete(buyerId, itemId, validFrom)) {
            throw new NotFoundException("Продажная цена не найдена");
        }
    }

    public record NewCounterparty(
            @NotBlank(message = "Введите наименование контрагента") @Size(max = 150) String name,
            @NotNull(message = "Выберите тип лица") Catalog.PartyType partyType,
            @NotNull(message = "Выберите вид контрагента") Catalog.CounterpartyKind kind
    ) {}

    public record NewItem(
            @NotBlank(message = "Введите наименование позиции") @Size(max = 150) String name,
            @NotNull(message = "Выберите категорию") Catalog.ItemCategory category,
            @NotBlank(message = "Введите единицу измерения") @Size(max = 30) String unit
    ) {}
}
