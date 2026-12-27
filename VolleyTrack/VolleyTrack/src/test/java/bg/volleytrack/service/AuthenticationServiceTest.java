package bg.volleytrack.service;

import bg.volleytrack.model.Gender;
import bg.volleytrack.model.Role;
import bg.volleytrack.model.User;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthenticationServiceTest {
    private final AuthenticationService service =
            new AuthenticationService(new InMemoryUserRepository());

    private void register() {
        service.registerPlayer("Ivan@Example.com", "password123", "Ivan", "Petrov",
                LocalDate.of(2009, 5, 1), Gender.MEN);
    }

    @Test
    void registeredUserIsAPlayerWithAHashedPassword() {
        register();
        User user = service.login("ivan@example.com", "password123").orElseThrow();

        assertEquals(Role.PLAYER, user.role());
        assertNotEquals("password123", user.passwordHash());
    }

    @Test
    void wrongPasswordIsRejected() {
        register();
        assertTrue(service.login("ivan@example.com", "wrong-password").isEmpty());
    }

    @Test
    void shortPasswordIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createFirstAdmin("admin@example.com", "short"));
    }

    @Test
    void playerCannotCreateCoaches() {
        register();
        User player = service.login("ivan@example.com", "password123").orElseThrow();

        assertThrows(SecurityException.class, () -> service.createCoach(
                player, "coach@example.com", "password123", "Maria", "Ivanova"));
    }
}
