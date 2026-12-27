package bg.volleytrack.service;

import bg.volleytrack.model.Gender;
import bg.volleytrack.model.Role;
import bg.volleytrack.model.User;
import bg.volleytrack.repository.UserRepository;
import org.mindrot.jbcrypt.BCrypt;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Optional;

public class AuthenticationService {
    private final UserRepository users;

    public AuthenticationService(UserRepository users) {
        this.users = users;
    }

    public Optional<User> login(String email, String password) {
        if (email == null || password == null) {
            return Optional.empty();
        }
        return users.findByEmail(normalize(email))
                .filter(user -> BCrypt.checkpw(password, user.passwordHash()));
    }

    /** Public sign-up always creates a player. */
    public void registerPlayer(String email, String password, String firstName, String lastName,
                               LocalDate dateOfBirth, Gender gender) {
        requireName(firstName);
        requireName(lastName);
        if (dateOfBirth == null || !dateOfBirth.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Enter a valid date of birth");
        }
        if (gender != Gender.MEN && gender != Gender.WOMEN) {
            throw new IllegalArgumentException("Choose a gender");
        }
        users.createPlayer(validEmail(email), hash(password), firstName.strip(), lastName.strip(),
                dateOfBirth, gender);
    }

    public void createCoach(User actor, String email, String password,
                            String firstName, String lastName) {
        if (actor == null || actor.role() != Role.ADMIN) {
            throw new SecurityException("Only an admin can create coaches");
        }
        requireName(firstName);
        requireName(lastName);
        users.createCoach(validEmail(email), hash(password), firstName.strip(), lastName.strip());
    }

    public boolean hasAdmin() {
        return users.existsWithRole(Role.ADMIN);
    }

    public void createFirstAdmin(String email, String password) {
        if (hasAdmin()) {
            throw new IllegalStateException("An admin already exists");
        }
        users.createAdmin(validEmail(email), hash(password));
    }

    private String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private String validEmail(String email) {
        String value = email == null ? "" : normalize(email);
        if (value.length() > 255 || !value.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new IllegalArgumentException("Enter a valid email");
        }
        return value;
    }

    private String hash(String password) {
        // BCrypt only uses the first 72 bytes of a password
        if (password == null || password.length() < 8
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("The password must be 8 to 72 characters "
                    + "(fewer if it uses Cyrillic)");
        }
        return BCrypt.hashpw(password, BCrypt.gensalt());
    }

    private void requireName(String name) {
        if (name == null || name.isBlank() || name.strip().length() > 50) {
            throw new IllegalArgumentException("Names must be 1 to 50 characters");
        }
    }
}
