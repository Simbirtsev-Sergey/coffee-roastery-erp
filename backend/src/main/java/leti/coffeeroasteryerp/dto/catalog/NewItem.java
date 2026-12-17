package leti.coffeeroasteryerp.dto.catalog;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record NewItem(
        @NotBlank(message = "Введите наименование позиции") @Size(max = 150) String name,
        @NotNull(message = "Выберите категорию") Catalog.ItemCategory category,
        @NotBlank(message = "Введите единицу измерения") @Size(max = 30) String unit
) {}
