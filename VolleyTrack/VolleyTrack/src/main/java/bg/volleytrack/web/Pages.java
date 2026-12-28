package bg.volleytrack.web;

import bg.volleytrack.model.Role;
import bg.volleytrack.model.User;

/** Builds the HTML. No SQL and no business rules here. */
final class Pages {
    private Pages() {
    }

    static String login(String message) {
        return page("Log in", message, """
                <form method="post" action="/login">
                  <label>Email <input type="email" name="email" required></label>
                  <label>Password <input type="password" name="password" required></label>
                  <button>Log in</button>
                </form>
                <p>New here? <a href="/register">Sign up as a player</a></p>
                """);
    }

    static String register(String message) {
        return page("Sign up", message, """
                <form method="post" action="/register">
                  <label>First name <input name="firstName" required maxlength="50"></label>
                  <label>Last name <input name="lastName" required maxlength="50"></label>
                  <label>Date of birth <input type="date" name="dateOfBirth" required></label>
                  <label>Gender <select name="gender">
                    <option value="MEN">Male</option><option value="WOMEN">Female</option>
                  </select></label>
                  <label>Email <input type="email" name="email" required></label>
                  <label>Password <input type="password" name="password" required minlength="8"></label>
                  <button>Sign up</button>
                </form>
                <p><a href="/login">Back to log in</a></p>
                """);
    }

    static String home(User user, String message) {
        String role = switch (user.role()) {
            case ADMIN -> "an admin";
            case COACH -> "a coach";
            case PLAYER -> "a player";
        };
        String body = "<p>Hello! You are " + role + ".</p><p>" + escape(user.email()) + "</p>";
        if (user.role() == Role.ADMIN) {
            body += """
                    <h2>Create a coach</h2>
                    <form method="post" action="/coaches">
                      <label>First name <input name="firstName" required maxlength="50"></label>
                      <label>Last name <input name="lastName" required maxlength="50"></label>
                      <label>Email <input type="email" name="email" required></label>
                      <label>Password <input type="password" name="password" required minlength="8"></label>
                      <button>Create coach</button>
                    </form>
                    """;
        }
        if (user.role() != Role.PLAYER) {
            body += "<p><a href=\"/players\">Search players</a></p>";
        }
        if (user.role() == Role.PLAYER) {
            body += "<p><a href=\"/stats\">My statistics and attendance</a></p>";
        }
        body += "<form method=\"post\" action=\"/logout\"><button>Log out</button></form>";
        return page("Home", message, body);
    }

    static String page(String title, String message, String body) {
        String notice = message == null ? "" : "<p><strong>" + escape(message) + "</strong></p>";
        return """
                <!doctype html>
                <html lang="en">
                <head>
                  <meta charset="utf-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1">
                  <title>VolleyTrack</title>
                  <style>
                    body { font-family: sans-serif; max-width: 24rem; margin: 3rem auto; padding: 0 1rem; }
                    label { display: block; margin-bottom: .8rem; }
                    input, select { display: block; width: 100%%; padding: .4rem; box-sizing: border-box; }
                    button { padding: .5rem 1.2rem; }
                  </style>
                </head>
                <body><nav><a href="/">Home</a> | <a href="/teams">Teams</a> | <a href="/trainings">Training</a></nav><h1>VolleyTrack: %s</h1>%s%s</body>
                </html>
                """.formatted(title, notice, body);
    }

    static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
