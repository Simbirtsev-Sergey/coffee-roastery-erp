package leti.coffeeroasteryerp.storage.user;

import leti.coffeeroasteryerp.model.User;
import leti.coffeeroasteryerp.storage.BaseStorage;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class UserDbStorage extends BaseStorage<User> implements UserStorage {
    private static final String CREATE_USER_QUERY = "INSERT INTO users(login, full_name, email, password, role, " +
            "enabled, created_at) " +
            "VALUES(?, ?, ?, ?, ?, ?, ?) ";
    public UserDbStorage(JdbcTemplate jdbc, RowMapper<User> mapper) {
        super(jdbc, mapper);
    }

    @Override
    public User create(final User user) {
        long id = insert(CREATE_USER_QUERY,
                user.getLogin(),
                user.getFullName(),
                user.getEmail(),
                user.getPassword(),
                user.getRole(),
                user.getEnabled(),
                user.getCreatedAt()
        );
        user.setId(id);
        return user;
    }
}
