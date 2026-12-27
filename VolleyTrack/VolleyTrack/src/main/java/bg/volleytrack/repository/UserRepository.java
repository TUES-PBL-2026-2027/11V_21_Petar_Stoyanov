package bg.volleytrack.repository;

import bg.volleytrack.model.Gender;
import bg.volleytrack.model.Role;
import bg.volleytrack.model.User;

import java.time.LocalDate;
import java.util.Optional;

public interface UserRepository {
    Optional<User> findByEmail(String email);

    boolean existsWithRole(Role role);

    void createAdmin(String email, String passwordHash);

    void createPlayer(String email, String passwordHash, String firstName, String lastName,
                      LocalDate dateOfBirth, Gender gender);

    void createCoach(String email, String passwordHash, String firstName, String lastName);
}
