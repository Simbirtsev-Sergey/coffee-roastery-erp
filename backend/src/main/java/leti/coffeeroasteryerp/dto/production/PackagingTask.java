package leti.coffeeroasteryerp.dto.production;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record PackagingTask(long id, String finishedItemName, long plannedPacks, Long actualPacks, String status,
                            String outputLotNumber, LocalDate expiresOn) {
    public record Create(
            @NotNull(message = "Выберите готовую продукцию") @Positive Long finishedItemId,
            @NotNull(message = "Укажите плановое количество упаковок") @Positive @Max(999_999_999_999L) Long plannedPacks
    ) {}

    public record Complete(
            @NotNull(message = "Укажите фактическое количество упаковок") @Positive @Max(999_999_999_999L) Long actualPacks,
            @NotNull(message = "Укажите срок годности выпускаемой партии") LocalDate expiresOn,
            @NotEmpty(message = "Укажите использованные партии") List<@NotNull @Valid Consumption> lines
    ) {}

    public record Consumption(
            @NotNull(message = "Выберите партию") @Positive Long lotId,
            @NotNull(message = "Укажите количество из партии") @Positive @Digits(integer = 12, fraction = 3)
            BigDecimal quantity
    ) {}

    public record Requirement(long itemId, String itemName, String unit,
                              @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal quantity,
                              @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal plannedQuantity) {}

    public record Details(PackagingTask task, List<Requirement> requirements) {}
}
