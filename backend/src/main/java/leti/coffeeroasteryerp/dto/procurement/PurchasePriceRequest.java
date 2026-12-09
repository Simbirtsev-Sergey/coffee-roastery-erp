package leti.coffeeroasteryerp.dto.procurement;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PurchasePriceRequest(
        @NotNull(message = "Выберите поставщика") @Positive Long supplierId,
        @NotNull(message = "Выберите позицию номенклатуры") @Positive Long itemId,
        @NotNull(message = "Укажите дату начала действия цены") LocalDate validFrom,
        @NotNull(message = "Укажите цену за единицу") @PositiveOrZero(message = "Цена не может быть отрицательной")
        @Digits(integer = 12, fraction = 6, message = "Цена должна содержать до 12 цифр и до 6 знаков после запятой")
        BigDecimal unitPrice
) {}
