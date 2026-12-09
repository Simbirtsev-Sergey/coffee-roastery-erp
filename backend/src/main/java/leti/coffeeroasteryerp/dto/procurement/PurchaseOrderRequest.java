package leti.coffeeroasteryerp.dto.procurement;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record PurchaseOrderRequest(
        @NotNull(message = "Выберите поставщика") @Positive Long supplierId,
        @NotNull(message = "Укажите плановую дату поставки") LocalDate plannedDeliveryDate,
        @NotEmpty(message = "Добавьте хотя бы одну позицию") List<@NotNull @Valid Line> lines
) {
    public record Line(
            @NotNull(message = "Выберите позицию номенклатуры") @Positive Long itemId,
            @NotNull(message = "Укажите количество") @Positive(message = "Количество должно быть больше нуля")
            @Digits(integer = 12, fraction = 6, message = "Количество должно содержать до 12 цифр и до 6 знаков после запятой")
            BigDecimal quantity
    ) {}
}
