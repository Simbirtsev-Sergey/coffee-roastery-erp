package leti.coffeeroasteryerp.dto.user;

import leti.coffeeroasteryerp.enums.Role;
import lombok.AccessLevel;
import lombok.Data;
import lombok.experimental.FieldDefaults;

import java.sql.Timestamp;

@Data
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UserDto {
    Long id;
    String login;
    String fullName;
    String email;
    Role role;
    Boolean enabled;
    Timestamp createdAt;
}
