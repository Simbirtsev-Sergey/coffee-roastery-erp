package leti.coffeeroasteryerp.dto.catalog;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.List;

public record PackagingSpecification(long id, long finishedItemId, String finishedItemName,
                                     long roastedCoffeeId, String roastedCoffeeName, String netWeightKg,
                                     List<Material> materials) {
    public record Material(long itemId, String itemName, String unit, String quantity) {}

    public record Request(
            @NotNull(message = "Выберите готовую продукцию") @Positive Long finishedItemId,
            @NotNull(message = "Выберите обжаренный кофе") @Positive Long roastedCoffeeId,
            @NotNull(message = "Укажите массу нетто") @Positive(message = "Масса нетто должна быть больше нуля")
            @Digits(integer = 12, fraction = 6, message = "Допустимо до 6 знаков после запятой") BigDecimal netWeightKg,
            @NotEmpty(message = "Укажите хотя бы один упаковочный материал") List<@NotNull @Valid MaterialRequest> materials
    ) {}

    public record MaterialRequest(
            @NotNull(message = "Выберите упаковочный материал") @Positive Long itemId,
            @NotNull(message = "Укажите норму расхода") @Positive(message = "Норма расхода должна быть больше нуля")
            @Digits(integer = 12, fraction = 6, message = "Допустимо до 6 знаков после запятой") BigDecimal quantity
    ) {}
}
