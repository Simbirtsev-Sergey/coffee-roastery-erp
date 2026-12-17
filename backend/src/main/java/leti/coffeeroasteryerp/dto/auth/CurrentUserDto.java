package leti.coffeeroasteryerp.dto.auth;

import leti.coffeeroasteryerp.enums.Role;
import lombok.AccessLevel;
import lombok.Data;
import lombok.experimental.FieldDefaults;

@Data
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CurrentUserDto {
    Long id;
    String login;
    String fullName;
    String email;
    Role role;
    Boolean mustChangePassword;
}