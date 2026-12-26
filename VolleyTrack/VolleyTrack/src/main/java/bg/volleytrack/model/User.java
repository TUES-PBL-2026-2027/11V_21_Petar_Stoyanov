package bg.volleytrack.model;

public record User(int id, String email, String passwordHash, Role role) {
}
