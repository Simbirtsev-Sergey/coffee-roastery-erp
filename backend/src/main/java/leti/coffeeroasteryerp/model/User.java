package leti.coffeeroasteryerp.model;

import leti.coffeeroasteryerp.enums.Role;
import lombok.AccessLevel;
import lombok.Data;
import lombok.experimental.FieldDefaults;

import java.sql.Timestamp;

@Data
@FieldDefaults(level = AccessLevel.PRIVATE)
public class User {
    Long id;
    String login;
    String fullName;
    String email;
    String passwordHash;
    Role role;
    Boolean mustChangePassword;
    Boolean enabled;
    Timestamp createdAt;
}
