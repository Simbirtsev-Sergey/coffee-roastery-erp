package leti.coffeeroasteryerp.dto.warehouse;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class WarehouseRequests {
    private WarehouseRequests() {}

    public record PurchaseReceipt(
            @NotNull @Positive Long orderId,
            @NotEmpty(message = "Добавьте хотя бы одну партию") List<@NotNull @Valid ReceiptLine> lines
    ) {}

    public record ReceiptLine(
            @NotNull(message = "Выберите позицию заказа") @Positive Long itemId,
            @NotBlank(message = "Введите номер партии") @Size(max = 80) String lotNumber,
            LocalDate expiresOn,
            @NotNull(message = "Укажите количество") @Positive(message = "Количество должно быть больше нуля")
            @Digits(integer = 12, fraction = 6, message = "Количество должно содержать до 12 цифр и до 6 знаков после запятой")
            BigDecimal quantity
    ) {}

    public record ProductionTransfer(
            @NotNull @Positive Long lotId,
            @NotNull(message = "Укажите количество") @Positive(message = "Количество должно быть больше нуля")
            @Digits(integer = 12, fraction = 6, message = "Количество должно содержать до 12 цифр и до 6 знаков после запятой")
            BigDecimal quantity
    ) {}

    public record FinishedGoodsReceipt(@NotNull @Positive Long lotId) {}
}
