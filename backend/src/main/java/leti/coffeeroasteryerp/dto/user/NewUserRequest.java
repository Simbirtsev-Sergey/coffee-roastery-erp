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
    String login;
    @NotBlank
    String fullName;
    @Email
    String email;
    @NotBlank
    String password;
    @NotBlank
    String role;
}
