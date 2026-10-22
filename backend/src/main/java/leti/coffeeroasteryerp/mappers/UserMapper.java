package leti.coffeeroasteryerp.mappers;

import leti.coffeeroasteryerp.dto.user.NewUserRequest;
import leti.coffeeroasteryerp.dto.user.UserDto;
import leti.coffeeroasteryerp.model.User;

import java.sql.Timestamp;
import java.time.Instant;

public class UserMapper {
    public static User mapToUser(final NewUserRequest request) {
        final User user = new User();

        user.setLogin(request.getLogin());
        user.setFullName(request.getFullName());
        user.setEmail(request.getEmail());
        user.setPassword(request.getPassword());
        user.setRole(request.getRole());
        user.setEnabled(true);
        user.setCreatedAt(Timestamp.from(Instant.now()));

        return user;
    }

    public static UserDto mapToUserDto(final User user) {
        final UserDto userDto = new UserDto();

        userDto.setId(user.getId());
        userDto.setLogin(user.getLogin());
        userDto.setFullName(user.getFullName());
        userDto.setEmail(user.getEmail());
        userDto.setRole(user.getRole());
        userDto.setEnabled(user.getEnabled());
        userDto.setCreatedAt(user.getCreatedAt());

        return userDto;
    }
}
