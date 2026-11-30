package leti.coffeeroasteryerp.mappers;

import leti.coffeeroasteryerp.dto.auth.CurrentUserDto;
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
        user.setRole(request.getRole());
        user.setEnabled(true);
        user.setMustChangePassword(true);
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

    public static CurrentUserDto mapToCurrentUserDto(final User user) {
        final CurrentUserDto currentUserDto = new CurrentUserDto();

        currentUserDto.setId(user.getId());
        currentUserDto.setLogin(user.getLogin());
        currentUserDto.setFullName(user.getFullName());
        currentUserDto.setEmail(user.getEmail());
        currentUserDto.setRole(user.getRole());
        currentUserDto.setMustChangePassword(user.getMustChangePassword());

        return currentUserDto;
    }
}