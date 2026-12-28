package bg.volleytrack.repository;

import bg.volleytrack.database.ConnectionFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Shared JDBC code. Values are always passed as parameters, never joined into the SQL. */
class JdbcSupport {
    private final ConnectionFactory connections;

    JdbcSupport(ConnectionFactory connections) {
        this.connections = connections;
    }

    interface RowMapper<T> {
        T map(ResultSet row) throws SQLException;
    }

    <T> List<T> query(String sql, RowMapper<T> mapper, Object... parameters) {
        try (Connection connection = connections.open();
             PreparedStatement statement = prepare(connection, sql, parameters);
             ResultSet result = statement.executeQuery()) {
            List<T> rows = new ArrayList<>();
            while (result.next()) {
                rows.add(mapper.map(result));
            }
            return rows;
        } catch (SQLException e) {
            throw new RepositoryException("Cannot read from the database", e);
        }
    }

    void update(String sql, String duplicateMessage, Object... parameters) {
        try (Connection connection = connections.open();
             PreparedStatement statement = prepare(connection, sql, parameters)) {
            statement.executeUpdate();
        } catch (SQLException e) {
            if ("23503".equals(e.getSQLState())) {
                throw new IllegalArgumentException("It is still in use and cannot be deleted");
            }
            if ("23505".equals(e.getSQLState())) {
                throw new IllegalArgumentException(duplicateMessage);
            }
            if ("23503".equals(e.getSQLState())) {
                throw new IllegalArgumentException("This record is used elsewhere or does not exist");
            }
            throw new RepositoryException("Cannot save to the database", e);
        }
    }

    private PreparedStatement prepare(Connection connection, String sql, Object[] parameters)
            throws SQLException {
        PreparedStatement statement = connection.prepareStatement(sql);
        for (int i = 0; i < parameters.length; i++) {
            statement.setObject(i + 1, parameters[i]);
        }
        return statement;
    }
}
