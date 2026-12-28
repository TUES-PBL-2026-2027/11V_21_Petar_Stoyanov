package bg.volleytrack.web;

import bg.volleytrack.model.*;
import bg.volleytrack.service.PlayerService;
import bg.volleytrack.service.TeamService;

import java.util.List;
import java.util.Map;

/** Squad and player pages. Rules and permissions stay in the services. */
class TeamPages {
    private final TeamService teams;
    private final PlayerService players;

    TeamPages(TeamService teams, PlayerService players) {
        this.teams = teams;
        this.players = players;
    }

    String list(User user, Map<String, String> query, String message) {
        StringBuilder body = new StringBuilder(filterForm("/teams", query, true));
        body.append("<ul>");
        for (Team team : teams.visibleTeams(user, gender(query), ageGroup(query), level(query))) {
            body.append("<li><a href=\"/team?id=").append(team.id()).append("\">")
                    .append(Pages.escape(team.name())).append("</a> (").append(team.gender())
                    .append(", ").append(team.ageGroup() == null ? "any age" : team.ageGroup())
                    .append(", ").append(team.level()).append(")</li>");
        }
        body.append("</ul>");
        if (user.role() == Role.ADMIN) {
            body.append("<h2>Create a team</h2><form method=\"post\" action=\"/teams\">")
                    .append("<label>Name <input name=\"name\" required maxlength=\"100\"></label>")
                    .append(select("gender", "Gender", Gender.values(), null, null))
                    .append(select("ageGroup", "Age group", AgeGroup.values(), "No age limit", null))
                    .append(select("level", "Level", Level.values(), null, null))
                    .append("<button>Create team</button></form>");
        }
        return Pages.page("Teams", message, body.toString());
    }

    String team(User user, int teamId, String message) {
        Team team = teams.view(user, teamId);
        List<TeamMember> members = players.roster(user, teamId);
        StringBuilder body = new StringBuilder("<h2>" + Pages.escape(team.name()) + "</h2>");
        if (!team.active()) {
            body.append("<p><strong>This team is not active.</strong></p>");
        }
        body.append("<ul>");
        for (TeamMember member : members) {
            body.append("<li>#").append(member.jerseyNumber()).append(' ')
                    .append(Pages.escape(member.firstName() + " " + member.lastName())).append(", ")
                    .append(member.position() == null ? "no position" : member.position());
            if (user.role() == Role.COACH) {
                body.append("<form method=\"post\" action=\"/team/remove\">")
                        .append(hidden("teamId", teamId)).append(hidden("playerId", member.playerId()))
                        .append("<button>Remove</button></form>");
                body.append("<form method=\"post\" action=\"/team/update\">")
                        .append(hidden("teamId", teamId)).append(hidden("playerId", member.playerId()))
                        .append(select("position", "Position", Position.values(), "No position",
                                member.position() == null ? null : member.position().name()))
                        .append("<label>Number <input type=\"number\" name=\"jersey\" value=\"")
                        .append(member.jerseyNumber()).append("\"></label><button>Change</button></form>");
            }
            body.append("</li>");
        }
        body.append("</ul>");
        if (user.role() != Role.PLAYER) {
            teams.squadAdvice(members).forEach(line -> body.append("<p>").append(line).append("</p>"));
            List<String> gaps = teams.positionGaps(members);
            if (!gaps.isEmpty()) {
                body.append("<p>Below the minimum: ").append(String.join("; ", gaps)).append("</p>");
            }
        }
        if (user.role() == Role.ADMIN) {
            body.append("<h2>Assign a coach</h2><form method=\"post\" action=\"/team/coach\">")
                    .append(hidden("teamId", teamId)).append("<label>Coach <select name=\"coachId\">");
            for (Coach coach : teams.coaches(user)) {
                body.append(option(coach.id(), coach.firstName() + " " + coach.lastName()));
            }
            body.append("</select></label><button>Assign</button>")
                    .append("<button formaction=\"/team/uncoach\">Remove coach</button></form>")
                    .append("<form method=\"post\" action=\"/team/")
                    .append(team.active() ? "deactivate" : "activate").append("\">")
                    .append(hidden("teamId", teamId)).append("<button>")
                    .append(team.active() ? "Deactivate team" : "Activate team").append("</button></form>");
        }
        if (user.role() == Role.COACH) {
            body.append("<h2>Add a player</h2><form method=\"post\" action=\"/team/player\">")
                    .append(hidden("teamId", teamId)).append("<label>Player <select name=\"playerId\">");
            for (Player player : players.candidates(user, teamId)) {
                body.append(option(player.id(), player.firstName() + " " + player.lastName()
                        + " (born " + player.dateOfBirth().getYear() + ")"));
            }
            body.append("</select></label>")
                    .append(select("position", "Position", Position.values(), "No position", null))
                    .append("<label>Jersey number <input type=\"number\" name=\"jersey\" min=\"1\" ")
                    .append("max=\"" + PlayerService.MAX_JERSEY_NUMBER + "\" required></label><button>Add player</button></form>");
        }
        body.append("<p><a class=\"back\" href=\"/teams\">&larr; Back to teams</a></p>");
        return Pages.page("Squad", message, body.toString());
    }

    String search(User user, Map<String, String> query) {
        StringBuilder body = new StringBuilder(filterForm("/players", query, false)).append("<ul>");
        for (Player player : players.search(user, gender(query), ageGroup(query), level(query))) {
            body.append("<li>").append(Pages.escape(player.firstName() + " " + player.lastName()))
                    .append(" (").append(player.gender()).append(", born ")
                    .append(player.dateOfBirth().getYear()).append(")</li>");
        }
        return Pages.page("Players", null, body.append("</ul>").toString());
    }

    void activateTeam(User user, Map<String, String> form) {
        teams.activate(user, number(form, "teamId"));
    }

    void createTeam(User user, Map<String, String> form) {
        teams.create(user, form.get("name"), gender(form), ageGroup(form), level(form));
    }

    void assignCoach(User user, Map<String, String> form) {
        teams.assignCoach(user, number(form, "teamId"), number(form, "coachId"));
    }

    void addPlayer(User user, Map<String, String> form) {
        players.addToTeam(user, number(form, "teamId"), number(form, "playerId"),
                value(form, "position", Position.class), number(form, "jersey"));
    }

    void removePlayer(User user, Map<String, String> form) {
        players.removeFromTeam(user, number(form, "teamId"), number(form, "playerId"));
    }

    void updatePlayer(User user, Map<String, String> form) {
        players.updateMember(user, number(form, "teamId"), number(form, "playerId"),
                value(form, "position", Position.class), number(form, "jersey"));
    }

    void removeCoach(User user, Map<String, String> form) {
        teams.unassignCoach(user, number(form, "teamId"), number(form, "coachId"));
    }

    void deactivateTeam(User user, Map<String, String> form) {
        teams.deactivate(user, number(form, "teamId"));
    }

    static int number(Map<String, String> values, String name) {
        try {
            return Integer.parseInt(values.getOrDefault(name, ""));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Missing or invalid value: " + name);
        }
    }

    private static <E extends Enum<E>> E value(Map<String, String> values, String name, Class<E> type) {
        String text = values.getOrDefault(name, "");
        return text.isEmpty() ? null : Enum.valueOf(type, text);
    }

    private static Gender gender(Map<String, String> values) {
        return value(values, "gender", Gender.class);
    }

    private static AgeGroup ageGroup(Map<String, String> values) {
        return value(values, "ageGroup", AgeGroup.class);
    }

    private static Level level(Map<String, String> values) {
        return value(values, "level", Level.class);
    }

    private String filterForm(String action, Map<String, String> query, boolean allowMixed) {
        Gender[] genders = allowMixed ? Gender.values() : new Gender[]{Gender.MEN, Gender.WOMEN};
        return "<form method=\"get\" action=\"" + action + "\">"
                + select("gender", "Gender", genders, "Any", query.get("gender"))
                + select("ageGroup", "Age group", AgeGroup.values(), "Any", query.get("ageGroup"))
                + select("level", "Level", Level.values(), "Any", query.get("level"))
                + "<button>Filter</button></form>";
    }

    private String select(String name, String label, Enum<?>[] values, String empty, String selected) {
        StringBuilder html = new StringBuilder("<label>" + label + " <select name=\"" + name + "\">");
        if (empty != null) {
            html.append("<option value=\"\">").append(empty).append("</option>");
        }
        for (Enum<?> value : values) {
            html.append("<option").append(value.name().equals(selected) ? " selected" : "")
                    .append('>').append(value.name()).append("</option>");
        }
        return html.append("</select></label>").toString();
    }

    private String option(int value, String text) {
        return "<option value=\"" + value + "\">" + Pages.escape(text) + "</option>";
    }

    private String hidden(String name, int value) {
        return "<input type=\"hidden\" name=\"" + name + "\" value=\"" + value + "\">";
    }
}
