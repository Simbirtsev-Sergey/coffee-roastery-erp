package leti.coffeeroasteryerp.dto.catalog;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record RoastDegree(long id, String name, String lossPercent) {
    public record Request(
            @NotBlank(message = "Введите наименование степени обжарки") @Size(max = 150) String name,
            @NotNull(message = "Укажите норматив ужарки")
            @PositiveOrZero(message = "Норматив ужарки не может быть отрицательным")
            @DecimalMax(value = "100", inclusive = false, message = "Норматив ужарки должен быть меньше 100%")
            @Digits(integer = 2, fraction = 6, message = "Допустимо до 6 знаков после запятой")
            BigDecimal lossPercent
    ) {}
}
