package leti.coffeeroasteryerp.storage.refresh;

import leti.coffeeroasteryerp.dto.auth.RefreshSession;
import leti.coffeeroasteryerp.storage.BaseStorage;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

@Repository
public class RefreshSessionDbStorage extends BaseStorage<RefreshSession> implements RefreshSessionStorage {

    private static final String CREATE_QUERY = """
            INSERT INTO refresh_sessions (user_id, token_hash, expires_at)
            VALUES (?, ?, ?)
            """;

    private static final String FIND_BY_TOKEN_HASH_QUERY = """
            SELECT id, user_id, token_hash, created_at, expires_at, revoked_at
            FROM refresh_sessions
            WHERE token_hash = ?
            """;

    private static final String ROTATE_QUERY = """
            UPDATE refresh_sessions
            SET token_hash = ?
            WHERE token_hash = ?
              AND revoked_at IS NULL
              AND expires_at > now()
            """;

    private static final String REVOKE_BY_TOKEN_HASH_QUERY = """
            UPDATE refresh_sessions
            SET revoked_at = now()
            WHERE token_hash = ?
              AND revoked_at IS NULL
            """;

    private static final String REVOKE_ALL_BY_USER_ID_QUERY = """
            UPDATE refresh_sessions
            SET revoked_at = now()
            WHERE user_id = ?
              AND revoked_at IS NULL
            """;

    public RefreshSessionDbStorage(final JdbcTemplate jdbc) {
        super(jdbc, (rs, rowNum) -> new RefreshSession(
                rs.getLong("id"),
                rs.getLong("user_id"),
                rs.getString("token_hash"),
                readInstant(rs, "created_at"),
                readInstant(rs, "expires_at"),
                readInstant(rs, "revoked_at")
        ));
    }

    @Override
    public void create(final Long userId, final String tokenHash, final Instant expiresAt) {
        jdbc.update(CREATE_QUERY, userId, tokenHash, expiresAt.atOffset(ZoneOffset.UTC));
    }

    @Override
    public Optional<RefreshSession> findByTokenHash(final String tokenHash) {
        return findOne(FIND_BY_TOKEN_HASH_QUERY, tokenHash);
    }

    @Override
    public boolean rotateToken(final String oldTokenHash, final String newTokenHash) {
        return jdbc.update(ROTATE_QUERY, newTokenHash, oldTokenHash) == 1;
    }

    @Override
    public void revokeByTokenHash(final String tokenHash) {
        jdbc.update(REVOKE_BY_TOKEN_HASH_QUERY, tokenHash);
    }

    @Override
    public void revokeAllByUserId(final Long userId) {
        jdbc.update(REVOKE_ALL_BY_USER_ID_QUERY, userId);
    }

    private static Instant readInstant(final ResultSet rs, final String column) throws SQLException {
        OffsetDateTime value = rs.getObject(column, OffsetDateTime.class);
        return value == null ? null : value.toInstant();
    }
}