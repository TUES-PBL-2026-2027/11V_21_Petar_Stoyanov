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

    /** A link to the page the user came from. Only the path is kept, so it stays on this site. */
    static String backLink(String referer) {
        String target = "/";
        if (referer != null) {
            try {
                var uri = java.net.URI.create(referer);
                String path = uri.getRawPath();
                if (path != null && path.startsWith("/") && !path.startsWith("//")) {
                    target = uri.getRawQuery() == null ? path : path + "?" + uri.getRawQuery();
                }
            } catch (IllegalArgumentException e) {
                target = "/";
            }
        }
        return "<p><a class=\"back\" href=\"" + escape(target) + "\">&larr; Go back</a></p>";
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
                    :root { --navy: #1f3a5f; --court: #e8833a; --ink: #1c2430; --bg: #eef3f9; --line: #c9d5e4; }
                    * { box-sizing: border-box; }
                    body { font-family: "Segoe UI", system-ui, sans-serif; line-height: 1.5; color: var(--ink);
                           background: var(--bg); max-width: 40rem; margin: 0 auto; padding: 0 1rem 3rem; }
                    nav { background: var(--navy); color: #7f95b3; margin: 0 -1rem; padding: .7rem 1rem; }
                    nav a { color: #fff; text-decoration: none; margin: 0 .4rem; font-weight: 600; }
                    nav a:hover { text-decoration: underline; }
                    h1 { font-family: Bahnschrift, "Segoe UI", sans-serif; font-size: 1.7rem; color: var(--ink);
                         margin: 1rem 0 1.5rem; padding: 1.4rem 1.2rem; border: 4px solid #fff; outline: 8px solid var(--court);
                         background: linear-gradient(90deg, transparent 66%%, #fff 66%%, #fff calc(66%% + 4px), transparent calc(66%% + 4px)) var(--court); }
                    h2 { color: var(--navy); font-size: 1.2rem; margin: 2rem 0 .6rem; border-bottom: 3px solid var(--court); }
                    a { color: var(--navy); }
                    form { background: #fff; border: 1px solid var(--line); border-radius: 6px; padding: 1rem; margin: .8rem 0; }
                    label { display: block; margin-bottom: .8rem; font-weight: 600; }
                    input, select { display: block; width: 100%%; margin-top: .2rem; padding: .55rem; font: inherit;
                                    font-weight: 400; border: 1px solid var(--line); border-radius: 4px; background: #fff; }
                    button { font: inherit; font-weight: 600; color: #fff; background: var(--navy); border: 0;
                             border-radius: 4px; padding: .55rem 1.2rem; margin-right: .5rem; cursor: pointer; }
                    button:hover { background: #2d5285; }
                    :focus-visible { outline: 3px solid var(--court); outline-offset: 2px; }
                    ul, ol { background: #fff; border: 1px solid var(--line); border-radius: 6px; padding: .3rem 1rem .3rem 2rem; }
                    ul:empty, ol:empty { display: none; }
                    li { padding: .45rem 0; }
                    li form { display: inline; border: 0; padding: 0; margin-left: .8rem; }
                    li button { font-size: .85rem; padding: .25rem .7rem; }
                    h1 svg { vertical-align: middle; margin-right: .4rem; }
                    .net { height: 18px; margin: 0 -1rem; border-bottom: 3px solid var(--navy);
                           background: repeating-linear-gradient(90deg, var(--line) 0 2px, transparent 2px 12px),
                                       repeating-linear-gradient(0deg, var(--line) 0 2px, transparent 2px 8px), #fff; }
                    .back { display: inline-block; font-weight: 600; padding: .4rem .9rem; background: #fff;
                            border: 2px solid var(--navy); border-radius: 4px; text-decoration: none; }
                    details { margin: .5rem 0 1rem; }
                    summary { cursor: pointer; font-weight: 600; }
                    .card { background: #fff; border: 1px solid var(--line); border-radius: 6px; padding: .7rem 1rem; }
                    input[type="checkbox"] { display: inline-block; width: auto; margin: 0 .5rem 0 0; vertical-align: middle; }
                  </style>
                </head>
                <body><nav><a href="/">Home</a> | <a href="/teams">Teams</a> | <a href="/matches">Matches</a> | <a href="/trainings">Training</a></nav><div class="net"></div><h1><svg width="38" height="38" viewBox="0 0 40 40" aria-hidden="true"><circle cx="20" cy="20" r="18" fill="#fff" stroke="#1f3a5f" stroke-width="2"/><path d="M20 2C28 12 28 22 20 20M38 22C27 29 18 27 20 20M6 32C5 19 13 14 20 20" fill="none" stroke="#1f3a5f" stroke-width="2"/></svg> VolleyTrack: %s</h1>%s%s</body>
                </html>
                """.formatted(title, notice, body);
    }

    static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
