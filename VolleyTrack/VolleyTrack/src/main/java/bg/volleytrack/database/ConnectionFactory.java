package bg.volleytrack.database;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Opens database connections. The password comes from DB_PASSWORD or the local .env file. */
public class ConnectionFactory {
    private static final String URL = "jdbc:postgresql://localhost:5432/volleytrack";
    private static final String USER = "volleytrack";

    public Connection open() throws SQLException {
        return DriverManager.getConnection(URL, USER, password());
    }

    private String password() {
        String fromEnvironment = System.getenv("DB_PASSWORD");
        if (fromEnvironment != null) {
            return fromEnvironment;
        }
        try {
            return Files.readAllLines(Path.of(".env")).stream()
                    .filter(line -> line.startsWith("DB_PASSWORD="))
                    .map(line -> line.substring("DB_PASSWORD=".length()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("DB_PASSWORD is missing in .env"));
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read the .env file", e);
        }
    }
}
