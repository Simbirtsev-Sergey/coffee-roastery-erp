package leti.coffeeroasteryerp.dto.user;

import lombok.Data;

import java.sql.Timestamp;

@Data
public class UserDto {
    Long id;
    String login;
    String fullName;
    String email;
    String role;
    Boolean enabled;
    Timestamp createdAt;
}
