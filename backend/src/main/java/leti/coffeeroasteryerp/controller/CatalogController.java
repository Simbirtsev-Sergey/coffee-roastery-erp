package leti.coffeeroasteryerp.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import leti.coffeeroasteryerp.model.Catalog;
import leti.coffeeroasteryerp.storage.CatalogStorage;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/catalogs")
public class CatalogController {
    private final CatalogStorage catalogStorage;

    public CatalogController(final CatalogStorage catalogStorage) {
        this.catalogStorage = catalogStorage;
    }

    @GetMapping
    public Catalog getCatalog() {
        return catalogStorage.findAll();
    }

    @PostMapping("/counterparties")
    @ResponseStatus(HttpStatus.CREATED)
    public void createCounterparty(@Valid @RequestBody final NewCounterparty request) {
        catalogStorage.createCounterparty(request.name().strip(), request.partyType(), request.kind());
    }

    @PostMapping("/items")
    @ResponseStatus(HttpStatus.CREATED)
    public void createItem(@Valid @RequestBody final NewItem request) {
        catalogStorage.createItem(request.name().strip(), request.category(), request.unit().strip());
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
