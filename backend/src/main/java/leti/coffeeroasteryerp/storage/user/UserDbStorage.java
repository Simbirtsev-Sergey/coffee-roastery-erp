package leti.coffeeroasteryerp.storage.user;

import leti.coffeeroasteryerp.enums.Role;
import leti.coffeeroasteryerp.model.User;
import leti.coffeeroasteryerp.storage.BaseStorage;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class UserDbStorage extends BaseStorage<User> implements UserStorage {
    private static final String CREATE_USER_QUERY = "INSERT INTO users(login, full_name, email, password_hash, role, " +
            "enabled, created_at, must_change_password) " +
            "VALUES(?, ?, ?, ?, ?, ?, ?, ?) ";

    private static final String EXISTS_BY_ROLE_QUERY = "SELECT COUNT(*) " +
            "FROM users " +
            "WHERE role = ?";
    private static final String FIND_BY_LOGIN_QUERY = "SELECT * " +
            "FROM users " +
            "WHERE login = ?";
    private static final String FIND_BY_ID_QUERY = "SELECT * " +
            "FROM users WHERE id = ?";
    private static final String FIND_BY_ID_FOR_UPDATE_QUERY = FIND_BY_ID_QUERY + " FOR UPDATE";
    private static final String MATCHES_ACTIVE_ACCESS_QUERY = """
        SELECT EXISTS (
            SELECT 1 FROM users
            WHERE id = ? AND enabled = TRUE AND role = ? AND must_change_password = ?
        )
        """;
    private static final String UPDATE_PASSWORD_QUERY =
            "UPDATE users SET password_hash = ?, must_change_password = FALSE WHERE id = ?";
    private static final String FIND_ALL_QUERY = "SELECT * FROM users ORDER BY full_name, id";

    private static final String SET_TEMPORARY_PASSWORD_QUERY = """
        UPDATE users
        SET password_hash = ?, must_change_password = TRUE
        WHERE id = ?
        """;

    private static final String UPDATE_USER_QUERY = """
        UPDATE users
        SET full_name = ?, email = ?, role = ?
        WHERE id = ?
        """;

    private static final String DELETE_USER_QUERY = "DELETE FROM users WHERE id = ?";

    private static final String UPDATE_STATUS_USERS_QUERY = """
        UPDATE users
        SET enabled = ?
        WHERE id = ?
        """;

    private static final String LOCK_ADMIN_ACCESS_CHANGES_QUERY =
            "SELECT pg_advisory_xact_lock(9009)";

    private static final String EXISTS_OTHER_ADMIN_WITH_ACCESS_QUERY = """
        SELECT EXISTS (
            SELECT 1
            FROM users
            WHERE role = 'ADMIN'
              AND enabled = TRUE
              AND must_change_password = FALSE
              AND id <> ?
        )
        """;

    public UserDbStorage(JdbcTemplate jdbc, RowMapper<User> mapper) {
        super(jdbc, mapper);
    }

    @Override
    public User create(final User user) {
        long id = insert(CREATE_USER_QUERY,
                user.getLogin(),
                user.getFullName(),
                user.getEmail(),
                user.getPasswordHash(),
                user.getRole().name(),
                user.getEnabled(),
                user.getCreatedAt(),
                user.getMustChangePassword()
        );
        user.setId(id);
        return user;
    }

    @Override
    public boolean existsByRole(final Role role) {
        return doesRowExist(EXISTS_BY_ROLE_QUERY, role.name());
    }

    @Override
    public Optional<User> findByLogin(final String login) {
        return findOne(FIND_BY_LOGIN_QUERY, login);
    }

    @Override
    public Optional<User> findById(final Long id) {
        return findOne(FIND_BY_ID_QUERY, id);
    }

    @Override
    public Optional<User> findByIdForUpdate(final Long id) {
        return findOne(FIND_BY_ID_FOR_UPDATE_QUERY, id);
    }

    @Override
    public boolean matchesActiveAccess(final long userId, final String role, final Boolean mustChangePassword) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                MATCHES_ACTIVE_ACCESS_QUERY, Boolean.class, userId, role, mustChangePassword
        ));
    }

    @Override
    public void updatePassword(final Long id, final String passwordHash) {
        update(UPDATE_PASSWORD_QUERY, passwordHash, id);
    }

    @Override
    public List<User> findAll() {
        return findMany(FIND_ALL_QUERY);
    }

    @Override
    public void setTemporaryPassword(final Long id, final String passwordHash) {
        update(SET_TEMPORARY_PASSWORD_QUERY, passwordHash, id);
    }

    @Override
    public void updateUser(final Long userId, final String fullName, final String email, final Role role) {
        update(UPDATE_USER_QUERY, fullName, email, role.name(), userId);
    }

    @Override
    public void deleteUser(final Long userId) {
        delete(DELETE_USER_QUERY, userId);
    }

    @Override
    public int updateUserStatus(final Long userId, final boolean enabled) {
        return jdbc.update(UPDATE_STATUS_USERS_QUERY, enabled, userId);
    }

    @Override
    public void lockAdminAccessChanges() {
        jdbc.execute(LOCK_ADMIN_ACCESS_CHANGES_QUERY);
    }

    @Override
    public boolean existsOtherAdminWithAccess(final Long userId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                EXISTS_OTHER_ADMIN_WITH_ACCESS_QUERY,
                Boolean.class,
                userId
        ));
    }
}
