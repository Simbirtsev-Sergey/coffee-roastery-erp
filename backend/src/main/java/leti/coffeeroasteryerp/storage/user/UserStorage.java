package leti.coffeeroasteryerp.storage.user;

import leti.coffeeroasteryerp.enums.Role;
import leti.coffeeroasteryerp.model.User;

import java.util.List;
import java.util.Optional;

public interface UserStorage {
    User create(final User user);

    boolean existsByRole(final Role role);

    Optional<User> findById(final Long id);

    Optional<User> findByIdForUpdate(final Long id);

    Optional<User> findByLogin(final String login);

    void updatePassword(final Long id, final String passwordHash);

    List<User> findAll();

    void setTemporaryPassword(Long id, String passwordHash);
}
