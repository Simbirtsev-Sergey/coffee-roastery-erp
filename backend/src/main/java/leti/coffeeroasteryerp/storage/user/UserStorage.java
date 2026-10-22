package leti.coffeeroasteryerp.storage.user;

import leti.coffeeroasteryerp.model.User;
import org.springframework.stereotype.Repository;

@Repository
public interface UserStorage {
    User create(final User user);
}
