package bg.volleytrack.web;

import bg.volleytrack.model.*;
import bg.volleytrack.service.MatchService;
import bg.volleytrack.service.TeamService;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Map;

import static bg.volleytrack.web.TeamPages.number;

public class MatchPages {
    private static final String[] LABELS = {"Serves", "Aces", "Serve errors", "Attacks", "Kills",
            "Attack errors", "Blocks", "Digs",
            "Perfect passes", "Good passes", "Poor passes", "Reception errors", "Setter assists"};

    private final MatchService matches;
    private final TeamService teams;
    private final LineupPages lineupPages;

    public MatchPages(MatchService matches, TeamService teams, LineupPages lineupPages) {
        this.lineupPages = lineupPages;
        this.matches = matches;
        this.teams = teams;
    }

    String list(User user) {
        StringBuilder body = new StringBuilder("<ul>");
        for (Match m : matches.schedule(user)) {
            body.append("<li><a href=\"/match?id=").append(m.id()).append("\">").append(title(m))
                    .append("</a></li>");
        }
        body.append("</ul>");
        if (user.role() == Role.COACH) {
            StringBuilder options = new StringBuilder();
            teams.visibleTeams(user, null, null, null).forEach(t -> options.append("<option value=\"")
                    .append(t.id()).append("\">").append(Pages.escape(t.name())).append("</option>"));
            body.append(form("/match/create", "Schedule match", "<label>Team <select name=\"teamId\">" + options
                    + "</select></label>" + input("Opponent", "opponent", "text") + input("Start", "startsAt", "datetime-local")
                    + "<label>Where <select name=\"home\"><option value=\"true\">Home</option>"
                    + "<option value=\"false\">Away</option></select></label>"));
        }
        return Pages.page("Matches", null, body.toString());
    }

    String match(User user, int id) {
        Match match = matches.view(user, id);
        boolean coach = user.role() == Role.COACH;
        StringBuilder body = new StringBuilder("<h2>" + title(match) + "</h2><p>");
        matches.sets(user, id).forEach(set -> body.append(set[0]).append('-').append(set[1]).append("&emsp;"));
        body.append("</p>");
        String hidden = "<input type=\"hidden\" name=\"id\" value=\"" + id + "\">";
        if (coach && match.isOpen()) {
            matches.warnings(user, id).forEach(w -> body.append("<p>").append(w).append("</p>"));
            body.append(form("/match/result", "Save result", hidden + input("Sets, ours first (25-20, 25-18)", "scores", "text")))
                    .append(form("/match/postpone", "Postpone", hidden + input("New time", "startsAt", "datetime-local")))
                    .append(form("/match/forfeit", "We forfeit", hidden + "<input type=\"hidden\" name=\"byUs\" value=\"true\">"))
                    .append(form("/match/forfeit", "Opponent forfeits", hidden + "<input type=\"hidden\" name=\"byUs\" value=\"false\">"));
        }
        if (coach) {
            body.append(lineupPages.section(user, match));
        }
        matches.entries(user, id).forEach((member, entry) -> {
            body.append("<h2>").append(Pages.escape(member.firstName() + " " + member.lastName())).append("</h2><p>")
                    .append(entry == null ? "Not marked yet" : entry.availability()
                            + (entry.selected() ? ", in the match squad" : "")).append("</p>");
            if (entry != null && entry.stats() != null) {
                for (int i = member.position() == Position.LIBERO ? 7 : 0; i < LABELS.length; i++) {
                    body.append(LABELS[i]).append(": ").append(entry.stats()[i]).append("&emsp;");
                }
                int[] s = entry.stats();
                if (member.position() != Position.LIBERO) {
                    body.append("<b>Total points: ").append(s[1] + s[4] + s[6]).append("</b>");
                }
            }
            String player = hidden + "<input type=\"hidden\" name=\"playerId\" value=\"" + member.playerId() + "\">";
            if (coach && match.isOpen()) {
                body.append(form("/match/select", "Save", player + "<label>Availability <select name=\"availability\">"
                        + "<option>AVAILABLE</option><option>SICK</option><option>INJURED</option><option>ABSENT</option>"
                        + "</select></label><label><input type=\"checkbox\" name=\"selected\">Pick for the match</label>"));
            } else if (coach && match.status().equals("PLAYED") && entry != null && entry.selected()) {
                StringBuilder fields = new StringBuilder(player);
                for (int i = 0; i < LABELS.length; i++) {
                    // The first seven are serve, attack and block numbers
                    if (member.position() == Position.LIBERO && i < 7) {
                        fields.append("<input type=\"hidden\" name=\"s" + i + "\" value=\"0\">");
                    } else {
                        fields.append(input(LABELS[i], "s" + i, "number"));
                    }
                }
                body.append("<details><summary>Enter statistics</summary>")
                        .append(form("/match/stats", "Save statistics", fields.toString())).append("</details>");
            }
        });
        body.append("<p><a class=\"back\" href=\"/matches\">&larr; Back to matches</a></p>");
        return Pages.page("Match", null, body.toString());
    }

    /** Handles a form and returns the page to open next. */
    String submit(User user, String path, Map<String, String> values) {
        switch (path) {
            case "/match/lineup" -> lineupPages.save(user, values);
            case "/match/create" -> {
                matches.create(user, number(values, "teamId"), values.get("opponent"), time(values),
                        "true".equals(values.get("home")));
                return "/matches";
            }
            case "/match/result" -> matches.result(user, number(values, "id"), values.getOrDefault("scores", ""));
            case "/match/postpone" -> matches.postpone(user, number(values, "id"), time(values));
            case "/match/forfeit" -> matches.forfeit(user, number(values, "id"), "true".equals(values.get("byUs")));
            case "/match/select" -> matches.select(user, number(values, "id"), number(values, "playerId"),
                    values.getOrDefault("availability", ""), values.containsKey("selected"));
            case "/match/stats" -> {
                int[] stats = new int[LABELS.length];
                for (int i = 0; i < stats.length; i++) {
                    stats[i] = number(values, "s" + i);
                }
                matches.recordStats(user, number(values, "id"), number(values, "playerId"), stats);
            }
            default -> throw new IllegalArgumentException("Unknown action");
        }
        return "/match?id=" + number(values, "id");
    }

    private static LocalDateTime time(Map<String, String> values) {
        try {
            return LocalDateTime.parse(values.getOrDefault("startsAt", ""));
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Enter a valid date and time");
        }
    }

    private String title(Match m) {
        return m.startsAt().toString().replace('T', ' ') + " vs " + Pages.escape(m.opponent())
                + (m.home() ? " (home) " : " (away) ") + m.status();
    }

    private String form(String action, String button, String fields) {
        return "<form method=\"post\" action=\"" + action + "\">" + fields + "<button>" + button + "</button></form>";
    }

    private String input(String label, String name, String type) {
        return "<label>" + label + " <input name=\"" + name + "\" type=\"" + type + "\" required></label>";
    }
}
