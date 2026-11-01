package leti.coffeeroasteryerp.storage.user;

import leti.coffeeroasteryerp.model.User;

public interface UserStorage {
    User create(final User user);
}
