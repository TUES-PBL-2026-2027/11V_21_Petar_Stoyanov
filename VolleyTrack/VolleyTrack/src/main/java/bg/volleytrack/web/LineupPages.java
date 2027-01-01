package bg.volleytrack.web;

import bg.volleytrack.model.*;
import bg.volleytrack.service.LineupService;

import java.util.*;

import static bg.volleytrack.web.TeamPages.number;

/** The court drawing and the form for the starting six. */
public class LineupPages {
    private static final int[] COURT_ORDER = {4, 3, 2, 5, 6, 1};

    private final LineupService lineups;

    public LineupPages(LineupService lineups) {
        this.lineups = lineups;
    }

    boolean isSaved(User user, Match match) {
        lineups.fillIfIncomplete(user, match.id());
        return lineups.lineup(user, match.id()).playerByZone().size() == COURT_ORDER.length;
    }

    String court(User user, Match match) {
        lineups.fillIfIncomplete(user, match.id());
        List<TeamMember> squad = lineups.squad(user, match.id());
        Lineup lineup = lineups.lineup(user, match.id());
        Map<Integer, String> names = names(squad, false);
        StringBuilder html = new StringBuilder("<h2>Starting six</h2><p>Net</p><div style=\"display:grid;"
                + "grid-template-columns:repeat(3,1fr);gap:8px;background:#f6c89f;padding:8px;border-radius:18px\">");
        for (int zone : COURT_ORDER) {
            Integer id = lineup.playerByZone().get(zone);
            html.append("<div style=\"background:#fff;padding:.7rem .3rem;text-align:center;border-radius:12px\"><b>")
                    .append(zone).append("</b><br>").append(names.getOrDefault(id, "-"))
                    .append(id != null && id == lineup.captainId() ? " (C)" : "")
                    .append(id != null && id == lineup.replacedId()
                            ? " / L " + names.getOrDefault(lineup.liberoId(), "") : "")
                    .append("</div>");
        }
        html.append("</div>");
        if (lineup.playerByZone().size() == COURT_ORDER.length) {
            Map<Integer, String> full = names(squad, true);
            html.append("<ul>");
            for (int zone = 1; zone <= COURT_ORDER.length; zone++) {
                html.append("<li>Zone ").append(zone).append(": ")
                        .append(full.getOrDefault(lineup.playerByZone().get(zone), "-")).append("</li>");
            }
            html.append("</ul>");
        } else {
            html.append("<p>Pick at least six players who are not liberos on the Players page.</p>");
        }
        lineups.warnings(lineup, squad)
                .forEach(w -> html.append("<p class=\"card\">Warning: ").append(w).append("</p>"));
        return html.toString();
    }

    String form(User user, Match match) {
        List<TeamMember> squad = lineups.squad(user, match.id());
        Lineup lineup = lineups.lineup(user, match.id());
        Map<Integer, String> choices = names(squad, true);
        List<Integer> starters = squad.stream().filter(m -> m.position() != Position.LIBERO)
                .map(TeamMember::playerId).toList();
        if (starters.size() < COURT_ORDER.length) {
            return "<p>Pick at least six players who are not liberos on the Players page.</p>";
        }
        StringBuilder html = new StringBuilder("<form method=\"post\" action=\"/match/lineup\">"
                + "<input type=\"hidden\" name=\"id\" value=\"" + match.id() + "\">");
        for (int zone = 1; zone <= COURT_ORDER.length; zone++) {
            // A different player is suggested for every zone
            Integer chosen = lineup.playerByZone().getOrDefault(zone, starters.get(zone - 1));
            html.append(select("Zone " + zone, "zone" + zone, choices, chosen));
        }
        Map<Integer, String> liberos = new LinkedHashMap<>();
        liberos.put(0, "No libero");
        squad.stream().filter(m -> m.position() == Position.LIBERO)
                .forEach(m -> liberos.put(m.playerId(), choices.get(m.playerId())));
        return html.append(select("Captain", "captain", choices, lineup.captainId()))
                .append(select("Libero", "libero", liberos, lineup.liberoId()))
                .append(select("Libero replaces", "replaced", choices, lineup.replacedId()))
                .append("<button>Save lineup</button></form>").toString();
    }

    private Map<Integer, String> names(List<TeamMember> squad, boolean withPosition) {
        Map<Integer, String> names = new LinkedHashMap<>();
        squad.forEach(m -> names.put(m.playerId(), "#" + m.jerseyNumber() + " " + Pages.escape(m.lastName())
                + (withPosition && m.position() != null ? " - " + m.position() : "")));
        return names;
    }

    void save(User user, Map<String, String> values) {
        Map<Integer, Integer> zones = new HashMap<>();
        for (int zone = 1; zone <= COURT_ORDER.length; zone++) {
            zones.put(zone, number(values, "zone" + zone));
        }
        int libero = number(values, "libero");
        lineups.save(user, number(values, "id"), new Lineup(zones, number(values, "captain"),
                libero, libero == 0 ? 0 : number(values, "replaced")));
    }

    private String select(String label, String name, Map<Integer, String> names, Integer chosen) {
        StringBuilder html = new StringBuilder("<label>" + label + " <select name=\"" + name + "\">");
        names.forEach((id, text) -> html.append("<option value=\"").append(id).append('"')
                .append(id.equals(chosen) ? " selected" : "").append('>').append(text).append("</option>"));
        return html.append("</select></label>").toString();
    }
}
