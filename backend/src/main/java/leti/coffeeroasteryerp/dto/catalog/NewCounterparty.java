package leti.coffeeroasteryerp.dto.catalog;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record NewCounterparty(
        @NotBlank(message = "Введите наименование контрагента") @Size(max = 150) String name,
        @NotNull(message = "Выберите тип лица") Catalog.PartyType partyType,
        @NotNull(message = "Выберите вид контрагента") Catalog.CounterpartyKind kind
) {}
