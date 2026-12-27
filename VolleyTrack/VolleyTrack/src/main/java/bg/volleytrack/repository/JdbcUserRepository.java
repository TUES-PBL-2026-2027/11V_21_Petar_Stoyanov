package bg.volleytrack.repository;

import bg.volleytrack.database.ConnectionFactory;
import bg.volleytrack.model.Gender;
import bg.volleytrack.model.Role;
import bg.volleytrack.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Optional;

public class JdbcUserRepository implements UserRepository {
    private static final String UNIQUE_VIOLATION = "23505";

    private final ConnectionFactory connections;

    public JdbcUserRepository(ConnectionFactory connections) {
        this.connections = connections;
    }

    @Override
    public Optional<User> findByEmail(String email) {
        String sql = "SELECT id, email, password_hash, role FROM users WHERE email = ?";
        try (Connection connection = connections.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, email);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return Optional.empty();
                }
                return Optional.of(new User(result.getInt("id"), result.getString("email"),
                        result.getString("password_hash"), Role.valueOf(result.getString("role"))));
            }
        } catch (SQLException e) {
            throw new RepositoryException("Cannot read the user", e);
        }
    }

    @Override
    public boolean existsWithRole(Role role) {
        String sql = "SELECT 1 FROM users WHERE role = ? LIMIT 1";
        try (Connection connection = connections.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, role.name());
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Cannot read the users", e);
        }
    }

    @Override
    public void createAdmin(String email, String passwordHash) {
        inTransaction(connection -> insertUser(connection, email, passwordHash, Role.ADMIN));
    }

    @Override
    public void createPlayer(String email, String passwordHash, String firstName, String lastName,
                             LocalDate dateOfBirth, Gender gender) {
        String sql = "INSERT INTO players (user_id, first_name, last_name, date_of_birth, gender) "
                + "VALUES (?, ?, ?, ?, ?)";
        inTransaction(connection -> {
            int userId = insertUser(connection, email, passwordHash, Role.PLAYER);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, userId);
                statement.setString(2, firstName);
                statement.setString(3, lastName);
                statement.setObject(4, dateOfBirth);
                statement.setString(5, gender.name());
                statement.executeUpdate();
            }
            return userId;
        });
    }

    @Override
    public void createCoach(String email, String passwordHash, String firstName, String lastName) {
        String sql = "INSERT INTO coaches (user_id, first_name, last_name) VALUES (?, ?, ?)";
        inTransaction(connection -> {
            int userId = insertUser(connection, email, passwordHash, Role.COACH);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, userId);
                statement.setString(2, firstName);
                statement.setString(3, lastName);
                statement.executeUpdate();
            }
            return userId;
        });
    }

    private int insertUser(Connection connection, String email, String passwordHash, Role role)
            throws SQLException {
        String sql = "INSERT INTO users (email, password_hash, role) VALUES (?, ?, ?) RETURNING id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, email);
            statement.setString(2, passwordHash);
            statement.setString(3, role.name());
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        }
    }

    /** Both rows (user and profile) are saved, or neither is. */
    private void inTransaction(SqlWork work) {
        try (Connection connection = connections.open()) {
            connection.setAutoCommit(false);
            try {
                work.run(connection);
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            if (UNIQUE_VIOLATION.equals(e.getSQLState())) {
                throw new DuplicateEmailException();
            }
            throw new RepositoryException("Cannot save the user", e);
        }
    }

    private interface SqlWork {
        int run(Connection connection) throws SQLException;
    }
}
