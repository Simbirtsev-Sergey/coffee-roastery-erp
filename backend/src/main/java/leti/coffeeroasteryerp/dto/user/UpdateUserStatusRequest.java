package leti.coffeeroasteryerp.dto.user;

import jakarta.validation.constraints.NotNull;

public record UpdateUserStatusRequest(
        @NotNull(message = "Укажите статус учётной записи в поле enabled") Boolean enabled
) {}
