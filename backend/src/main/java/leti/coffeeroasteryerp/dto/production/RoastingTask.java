package leti.coffeeroasteryerp.dto.production;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record RoastingTask(long id, long greenLotId, String greenLotNumber, String greenCoffeeName, String roastDegree,
                          String lossPercent, String plannedGreenKg, String plannedRoastedKg, String actualGreenKg,
                          String actualRoastedKg, String actualLossPercent, String status, String outputLotNumber) {
    public record Create(
            @NotNull(message = "Выберите партию зелёного кофе") @Positive Long greenLotId,
            @NotNull(message = "Выберите степень обжарки") @Positive Long roastDegreeId,
            @NotNull(message = "Укажите плановую массу") @Positive @Digits(integer = 12, fraction = 6)
            BigDecimal plannedGreenKg
    ) {}

    public record ActualMass(
            @Positive(message = "Масса до обжарки должна быть положительной") @Digits(integer = 12, fraction = 6)
            BigDecimal actualGreenKg,
            @Positive(message = "Масса после обжарки должна быть положительной") @Digits(integer = 12, fraction = 6)
            BigDecimal actualRoastedKg
    ) {}

    public record Complete(@NotNull(message = "Выберите обжаренный кофе") @Positive Long roastedItemId) {}
}
