package leti.coffeeroasteryerp.dto.user;

import jakarta.validation.constraints.*;
import leti.coffeeroasteryerp.enums.Role;
import lombok.AccessLevel;
import lombok.Data;
import lombok.experimental.FieldDefaults;

@Data
@FieldDefaults(level = AccessLevel.PRIVATE)
public class NewUserRequest {
    @NotBlank
    @Size(
            max = 50,
            message = "Логин не должен превышать 50 символов"
    )
    @Pattern(
            regexp = "[A-Za-z0-9._-]+",
            message = "Логин может содержать только латинские буквы, цифры, точку, дефис и подчёркивание"
    )
    String login;
    @NotBlank
    @Size(
            max = 150,
            message = "ФИО не должен превышать 150 символов"
    )
    String fullName;
    @Email
    @NotBlank
    @Size(
            max = 150,
            message = "Email не должен превышать 150 символов"
    )
    String email;
    @NotNull
    Role role;
}
