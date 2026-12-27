package bg.volleytrack;

import bg.volleytrack.database.ConnectionFactory;
import bg.volleytrack.repository.JdbcUserRepository;
import bg.volleytrack.service.AuthenticationService;
import bg.volleytrack.web.WebServer;

import java.io.IOException;
import java.nio.charset.Charset;
import java.util.Scanner;

public class Main {
    private static final int PORT = 8080;

    public static void main(String[] args) throws IOException {
        var users = new JdbcUserRepository(new ConnectionFactory());
        var authentication = new AuthenticationService(users);

        if (!authentication.hasAdmin()) {
            createAdmin(authentication);
        }

        new WebServer(authentication).start(PORT);
        System.out.println("VolleyTrack is running at http://localhost:" + PORT);
    }

    private static void createAdmin(AuthenticationService authentication) {
        Scanner input = new Scanner(System.in, Charset.defaultCharset());
        System.out.println("No admin yet. Create one now.");
        while (true) {
            System.out.print("Admin email: ");
            String email = input.nextLine();
            System.out.print("Admin password (at least 8 characters, visible while typing): ");
            String password = input.nextLine();
            try {
                authentication.createFirstAdmin(email, password);
                System.out.println("Admin created.");
                return;
            } catch (IllegalArgumentException e) {
                System.out.println(e.getMessage());
            }
        }
    }
}
