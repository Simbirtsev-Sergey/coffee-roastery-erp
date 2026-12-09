package leti.coffeeroasteryerp.dto.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import leti.coffeeroasteryerp.enums.Role;

public record UpdateUserRequest(
        @NotBlank(message = "Введите ФИО")
        @Size(max = 150, message = "ФИО не должно превышать 150 символов")
        String fullName,

        @NotBlank(message = "Введите email")
        @Email(message = "Некорректный email")
        @Size(max = 150, message = "Email не должен превышать 150 символов")
        String email,

        @NotNull(message = "Выберите роль")
        Role role
) {}
