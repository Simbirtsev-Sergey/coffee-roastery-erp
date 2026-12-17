package leti.coffeeroasteryerp.dal.mappers;

import leti.coffeeroasteryerp.enums.Role;
import leti.coffeeroasteryerp.model.User;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;
import java.sql.SQLException;

@Component
public class UserRowMappers implements RowMapper<User> {
    @Override
    public User mapRow(ResultSet resultSet, int rowNum) throws SQLException {
        User user = new User();

        user.setId(resultSet.getLong("id"));
        user.setLogin(resultSet.getString("login"));
        user.setFullName(resultSet.getString("full_name"));
        user.setEmail(resultSet.getString("email"));
        user.setPasswordHash(resultSet.getString("password_hash"));
        user.setRole(Role.valueOf(resultSet.getString("role")));
        user.setMustChangePassword(resultSet.getBoolean("must_change_password"));
        user.setEnabled(resultSet.getBoolean("enabled"));
        user.setCreatedAt(resultSet.getTimestamp("created_at"));

        return user;
    }
}
