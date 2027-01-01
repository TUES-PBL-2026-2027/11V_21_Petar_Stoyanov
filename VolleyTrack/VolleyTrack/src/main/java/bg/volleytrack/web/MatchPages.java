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

    String page(User user, String path, Map<String, String> query) {
        if (path.equals("/matches")) {
            return list(user);
        }
        Match match = matches.view(user, number(query, "id"));
        return switch (path) {
            case "/match/players" -> squad(user, match);
            case "/match/lineup" -> lineup(user, match, query.containsKey("edit"));
            default -> overview(user, match);
        };
    }

    private String overview(User user, Match match) {
        boolean coach = user.role() == Role.COACH;
        StringBuilder body = new StringBuilder("<h2>" + title(match) + "</h2><p>");
        matches.sets(user, match.id())
                .forEach(set -> body.append(set[0]).append('-').append(set[1]).append("&emsp;"));
        body.append("</p>");
        String hidden = hidden("id", match.id());
        if (coach) {
            body.append("<p>").append(link("/match/players?id=" + match.id(), "Players"))
                    .append(' ').append(link("/match/lineup?id=" + match.id(), "Lineup")).append("</p>");
            body.append(lineupPages.court(user, match));
        }
        if (coach && match.isOpen()) {
            body.append(form("/match/result", "Save result", hidden + input("Sets, ours first (25-20, 25-18)", "scores", "text")))
                    .append(form("/match/postpone", "Postpone", hidden + input("New time", "startsAt", "datetime-local")))
                    .append(form("/match/forfeit", "We forfeit", hidden + hidden("byUs", "true")))
                    .append(form("/match/forfeit", "Opponent forfeits", hidden + hidden("byUs", "false")));
        }
        if (!match.isOpen()) {
            matches.entries(user, match.id()).forEach((member, entry) -> statistics(body, user, match, member, entry));
        }
        body.append("<p>").append(link("/matches", "&larr; Back to matches")).append("</p>");
        return Pages.page("Match", null, body.toString());
    }

    private void statistics(StringBuilder body, User user, Match match, TeamMember member, MatchEntry entry) {
        if (entry == null || !entry.selected()) {
            return;
        }
        boolean libero = member.position() == Position.LIBERO;
        body.append("<h2>").append(name(member)).append("</h2>");
        if (entry.stats() != null) {
            int[] s = entry.stats();
            body.append("<p>");
            for (int i = libero ? 7 : 0; i < LABELS.length; i++) {
                body.append(LABELS[i]).append(": ").append(s[i]).append("&emsp;");
            }
            if (!libero) {
                body.append("<b>Total points: ").append(s[1] + s[4] + s[6]).append("</b>");
            }
            body.append("</p>");
        }
        if (user.role() == Role.COACH && match.status().equals("PLAYED")) {
            StringBuilder fields = new StringBuilder(hidden("id", match.id()) + hidden("playerId", member.playerId()));
            for (int i = 0; i < LABELS.length; i++) {
                // The first seven are serve, attack and block numbers
                fields.append(libero && i < 7 ? hidden("s" + i, 0) : input(LABELS[i], "s" + i, "number"));
            }
            body.append("<details><summary>Enter statistics</summary>")
                    .append(form("/match/stats", "Save statistics", fields.toString())).append("</details>");
        }
    }

    /** Picked players are listed once at the top and are not repeated below. */
    private String squad(User user, Match match) {
        StringBuilder picked = new StringBuilder("<ul>");
        StringBuilder others = new StringBuilder();
        int[] count = {0};
        matches.entries(user, match.id()).forEach((member, entry) -> {
            String ids = hidden("id", match.id()) + hidden("playerId", member.playerId());
            String text = name(member) + (member.position() == null ? "" : " - " + member.position());
            if (entry != null && entry.selected()) {
                count[0]++;
                picked.append("<li>").append(text);
                if (match.isOpen()) {
                    picked.append(form("/match/select", "Remove", ids + hidden("availability", "AVAILABLE")));
                }
                picked.append("</li>");
                return;
            }
            String saved = entry == null ? "AVAILABLE" : entry.availability();
            others.append("<h2>").append(text).append("</h2><p>")
                    .append(entry == null ? "Not marked yet" : saved).append("</p>");
            if (match.isOpen() && user.role() == Role.COACH) {
                String options = "<option>AVAILABLE</option><option>SICK</option><option>INJURED</option><option>ABSENT</option>"
                        .replace("<option>" + saved, "<option selected>" + saved);
                others.append(form("/match/select", "Save", ids + "<label>Availability <select name=\"availability\">"
                        + options + "</select></label><label><input type=\"checkbox\" name=\"selected\">Pick for the match</label>"));
            }
        });
        StringBuilder body = new StringBuilder("<h2>In the match squad: " + count[0] + " of 14</h2>")
                .append(picked).append("</ul>");
        if (user.role() == Role.COACH && match.isOpen()) {
            matches.warnings(user, match.id()).forEach(w -> body.append("<p>").append(w).append("</p>"));
        }
        body.append(others).append("<p>").append(link("/match?id=" + match.id(), "&larr; Back to match")).append("</p>");
        return Pages.page("Players", null, body.toString());
    }

    private String lineup(User user, Match match, boolean edit) {
        boolean saved = lineupPages.isSaved(user, match);
        StringBuilder body = new StringBuilder(lineupPages.court(user, match));
        if (match.isOpen() && (edit || !saved)) {
            body.append(lineupPages.form(user, match));
        } else if (match.isOpen()) {
            body.append("<p><b>Lineup saved.</b> ")
                    .append(link("/match/lineup?id=" + match.id() + "&edit=1", "Change lineup")).append("</p>");
        }
        body.append("<p>").append(link("/match?id=" + match.id(), "&larr; Back to match")).append("</p>");
        return Pages.page("Lineup", null, body.toString());
    }

    private String name(TeamMember member) {
        return "#" + member.jerseyNumber() + " " + Pages.escape(member.firstName() + " " + member.lastName());
    }

    private String link(String target, String text) {
        return "<a class=\"back\" href=\"" + target + "\">" + text + "</a>";
    }

    private String hidden(String name, Object value) {
        return "<input type=\"hidden\" name=\"" + name + "\" value=\"" + value + "\">";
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
        String next = switch (path) {
            case "/match/select" -> "/match/players";
            case "/match/lineup" -> "/match/lineup";
            default -> "/match";
        };
        return next + "?id=" + number(values, "id");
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
