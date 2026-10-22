package leti.coffeeroasteryerp.dto.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.Data;
import lombok.experimental.FieldDefaults;

@Data
@FieldDefaults(level = AccessLevel.PRIVATE)
public class NewUserRequest {
    @NotBlank
    @NotNull
    String login;
    @NotBlank
    @NotNull
    String fullName;
    @Email
    String email;
    @NotBlank
    @NotNull
    String password;
    @NotBlank
    @NotNull
    String role;
}
