package leti.coffeeroasteryerp.dto.sales;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SalesPrice(Long buyerId, String buyerName, long itemId, String itemName, LocalDate validFrom, String unitPrice) {
    public record Request(
            @Positive Long buyerId,
            @NotNull(message = "Выберите готовую продукцию") @Positive Long itemId,
            @NotNull(message = "Укажите дату начала действия цены") LocalDate validFrom,
            @NotNull(message = "Укажите цену за упаковку") @PositiveOrZero(message = "Цена не может быть отрицательной")
            @Digits(integer = 12, fraction = 6, message = "Цена должна содержать до 12 цифр и до 6 знаков после запятой")
            BigDecimal unitPrice
    ) {}
}
