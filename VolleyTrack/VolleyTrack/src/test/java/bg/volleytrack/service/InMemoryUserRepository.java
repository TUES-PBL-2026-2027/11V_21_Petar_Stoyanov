package bg.volleytrack.service;

import bg.volleytrack.model.Gender;
import bg.volleytrack.model.Role;
import bg.volleytrack.model.User;
import bg.volleytrack.repository.DuplicateEmailException;
import bg.volleytrack.repository.UserRepository;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Replaces the database in tests. */
class InMemoryUserRepository implements UserRepository {
    private final Map<String, User> users = new HashMap<>();

    @Override
    public Optional<User> findByEmail(String email) {
        return Optional.ofNullable(users.get(email));
    }

    @Override
    public boolean existsWithRole(Role role) {
        return users.values().stream().anyMatch(user -> user.role() == role);
    }

    @Override
    public void createAdmin(String email, String passwordHash) {
        add(email, passwordHash, Role.ADMIN);
    }

    @Override
    public void createPlayer(String email, String passwordHash, String firstName, String lastName,
                             LocalDate dateOfBirth, Gender gender) {
        add(email, passwordHash, Role.PLAYER);
    }

    @Override
    public void createCoach(String email, String passwordHash, String firstName, String lastName) {
        add(email, passwordHash, Role.COACH);
    }

    private void add(String email, String passwordHash, Role role) {
        if (users.containsKey(email)) {
            throw new DuplicateEmailException();
        }
        users.put(email, new User(users.size() + 1, email, passwordHash, role));
    }
}
