package leti.coffeeroasteryerp.dto.sales;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.List;

public record SalesOrderRequest(
        @NotNull(message = "Выберите покупателя") @Positive Long buyerId,
        @NotEmpty(message = "Добавьте хотя бы одну позицию") List<@NotNull @Valid Line> lines
) {
    public record Line(
            @NotNull(message = "Выберите готовую продукцию") @Positive Long itemId,
            @NotNull(message = "Укажите количество упаковок") @Positive(message = "Количество должно быть больше нуля")
            @Digits(integer = 12, fraction = 0, message = "Количество упаковок должно быть целым числом до 12 цифр")
            BigDecimal quantity
    ) {}
}
