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

    String section(User user, Match match) {
        List<TeamMember> squad = lineups.squad(user, match.id());
        Lineup lineup = lineups.lineup(user, match.id());
        Map<Integer, String> names = new LinkedHashMap<>();
        squad.forEach(m -> names.put(m.playerId(),
                "#" + m.jerseyNumber() + " " + Pages.escape(m.lastName())));
        StringBuilder html = new StringBuilder("<h2>Starting six</h2><p>Net</p><div style=\"display:grid;"
                + "grid-template-columns:repeat(3,1fr);gap:3px;background:#fff;border:6px solid #e8833a\">");
        for (int zone : COURT_ORDER) {
            Integer id = lineup.playerByZone().get(zone);
            html.append("<div style=\"background:#e8833a;padding:1rem .3rem;text-align:center\"><b>")
                    .append(zone).append("</b><br>").append(names.getOrDefault(id, "-"))
                    .append(id != null && id == lineup.captainId() ? " (C)" : "").append("</div>");
        }
        html.append("</div>");
        squad.stream().filter(m -> m.position() == Position.LIBERO)
                .forEach(m -> html.append("<p>Libero: ").append(names.get(m.playerId())).append("</p>"));
        if (names.containsKey(lineup.captainId())) {
            html.append("<p>Captain: ").append(names.get(lineup.captainId())).append("</p>");
        }
        if (match.isOpen() && !squad.isEmpty()) {
            html.append("<form method=\"post\" action=\"/match/lineup\"><input type=\"hidden\" name=\"id\" value=\"")
                    .append(match.id()).append("\">");
            for (int zone = 1; zone <= COURT_ORDER.length; zone++) {
                html.append(select("Zone " + zone, "zone" + zone, names, lineup.playerByZone().get(zone)));
            }
            html.append(select("Captain", "captain", names, lineup.captainId()))
                    .append("<button>Save lineup</button></form>");
        }
        return html.toString();
    }

    void save(User user, Map<String, String> values) {
        Map<Integer, Integer> zones = new HashMap<>();
        for (int zone = 1; zone <= COURT_ORDER.length; zone++) {
            zones.put(zone, number(values, "zone" + zone));
        }
        lineups.save(user, number(values, "id"), new Lineup(zones, number(values, "captain")));
    }

    private String select(String label, String name, Map<Integer, String> names, Integer chosen) {
        StringBuilder html = new StringBuilder("<label>" + label + " <select name=\"" + name + "\">");
        names.forEach((id, text) -> html.append("<option value=\"").append(id).append('"')
                .append(id.equals(chosen) ? " selected" : "").append('>').append(text).append("</option>"));
        return html.append("</select></label>").toString();
    }
}
