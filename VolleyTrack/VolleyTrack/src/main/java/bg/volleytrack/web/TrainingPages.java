package bg.volleytrack.web;

import bg.volleytrack.model.*;
import bg.volleytrack.service.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;

/** Training, exercise and statistics pages. */
class TrainingPages {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final TeamService teams;
    private final PlayerService players;
    private final TrainingService trainings;
    private final ExerciseService exercises;
    private final StatisticsService statistics;

    TrainingPages(TeamService teams, PlayerService players, TrainingService trainings,
                  ExerciseService exercises, StatisticsService statistics) {
        this.teams = teams;
        this.players = players;
        this.trainings = trainings;
        this.exercises = exercises;
        this.statistics = statistics;
    }

    String list(User user) {
        StringBuilder body = new StringBuilder("<h2>Upcoming</h2><ul>");
        trainings.upcoming(user).forEach(session -> body.append(link(user, session)));
        body.append("</ul>");
        if (user.role() == Role.COACH) {
            for (Team team : teams.visibleTeams(user, null, null, null)) {
                body.append("<h2>").append(Pages.escape(team.name())).append("</h2><ul>");
                trainings.sessions(user, team.id()).forEach(session -> body.append(link(user, session)));
                body.append("</ul><p class=\"card\"><a href=\"/teamstats?teamId=").append(team.id())
                        .append("\">Team statistics</a></p><form method=\"post\" action=\"/training\">")
                        .append(hidden("teamId", team.id()))
                        .append("<label>Start <input type=\"datetime-local\" name=\"startsAt\" required></label>")
                        .append(number("duration", "Minutes", 90)).append(number("intensity", "Intensity 1-10", 5))
                        .append("<button>Create session</button></form>");
            }
            body.append("<h2>Exercise library</h2><ul>");
            for (Exercise exercise : exercises.all(user)) {
                body.append("<li>").append(Pages.escape(exercise.name())).append(" (").append(exercise.category())
                        .append(", ").append(exercise.difficulty())
                        .append(")<form method=\"post\" action=\"/exercises/delete\">")
                        .append(hidden("exerciseId", exercise.id())).append("<button>Delete</button></form></li>");
            }
            body.append("</ul><form method=\"post\" action=\"/exercises\">")
                    .append("<label>Name <input name=\"name\" required maxlength=\"100\"></label>")
                    .append(select("category", "Category", ExerciseCategory.values()))
                    .append(number("difficulty", "Difficulty 1-5", 3))
                    .append("<label>Description <input name=\"description\"></label>")
                    .append("<button>Add exercise</button></form>");
        }
        return Pages.page("Training", null, body.toString());
    }

    String session(User user, int sessionId) {
        TrainingSession session = trainings.view(user, sessionId);
        StringBuilder body = new StringBuilder("<p>" + session.startsAt().format(DATE) + ", "
                + session.durationMinutes() + " min, intensity " + session.intensity() + "</p>");
        if (user.role() != Role.COACH) {
            return Pages.page("Session", null, body.toString());
        }
        List<Exercise> library = exercises.all(user);
        body.append("<h2>Exercises</h2><ol>");
        for (SessionExercise item : trainings.exercises(user, sessionId)) {
            library.stream().filter(e -> e.id() == item.exerciseId()).findFirst().ifPresent(e -> body
                    .append("<li>").append(Pages.escape(e.name())).append(", ")
                    .append(item.plannedDuration()).append(" min</li>"));
        }
        body.append("</ol><form method=\"post\" action=\"/training/exercise\">")
                .append(hidden("sessionId", sessionId)).append("<label>Exercise <select name=\"exerciseId\">");
        for (Exercise exercise : library) {
            body.append("<option value=\"").append(exercise.id()).append("\">")
                    .append(Pages.escape(exercise.name())).append("</option>");
        }
        body.append("</select></label>").append(number("minutes", "Minutes", 15))
                .append("<button>Add to session</button></form>");
        var saved = trainings.attendance(user, sessionId);
        for (TeamMember member : players.roster(user, session.teamId())) {
            AttendanceStatus status = saved.get(member.playerId());
            boolean attended = status == AttendanceStatus.PRESENT || status == AttendanceStatus.LATE;
            String attendanceSelect = select("status", "Attendance", AttendanceStatus.values());
            if (status != null) {
                attendanceSelect = attendanceSelect.replace(">" + status + "</option>",
                        " selected>" + status + "</option>");
            }
            body.append("<h2>").append(Pages.escape(member.firstName() + " " + member.lastName()))
                    .append("</h2><form method=\"post\" action=\"/training/attendance\">")
                    .append(hidden("sessionId", sessionId)).append(hidden("playerId", member.playerId()))
                    .append(attendanceSelect)
                    .append("<button>Save attendance</button></form>")
                    .append("<p>Saved attendance: ").append(status == null ? "not saved yet" : status)
                    .append("</p>");
            if (!attended) {
                body.append("<p>Statistics open after you save PRESENT or LATE.</p>");
                continue;
            }
            body.append("<details><summary>Statistics</summary><form method=\"post\" action=\"/training/stats\">")
                    .append(hidden("sessionId", sessionId)).append(hidden("playerId", member.playerId()));
            for (String field : new String[]{"serves", "serveAces", "serveErrors", "attacks",
                    "attackKills", "attackErrors", "blocks", "digs"}) {
                body.append(number(field, field, 0));
            }
            body.append("<button>Save statistics</button></form></details>");
        }
        body.append("<p><a class=\"back\" href=\"/trainings\">&larr; Back to training</a></p>");
        return Pages.page("Session", null, body.toString());
    }

    String playerStatistics(User user, Map<String, String> query) {
        int playerId = user.role() == Role.PLAYER && !query.containsKey("playerId")
                ? players.ownId(user) : TeamPages.number(query, "playerId");
        List<StatisticsEntry> history = statistics.history(user, playerId);
        StringBuilder body = new StringBuilder("<h2>Total</h2>")
                .append(describe(statistics.summarize(history))).append("<h2>Progress</h2><ul>");
        for (StatisticsEntry entry : history) {
            body.append("<li>").append(entry.startsAt().format(DATE)).append(": ")
                    .append(describe(statistics.summarize(List.of(entry)))).append("</li>");
        }
        body.append("</ul><h2>Attendance</h2><ul>");
        for (AttendanceEntry entry : trainings.attendanceHistory(user, playerId)) {
            body.append("<li>").append(entry.startsAt().format(DATE)).append(": ")
                    .append(entry.attendance().status()).append("</li>");
        }
        return Pages.page("Statistics", null, body.append("</ul>").toString());
    }

    String teamStatistics(User user, int teamId) {
        StringBuilder body = new StringBuilder("<ul>");
        statistics.teamSummary(user, teamId).forEach((member, summary) -> body
                .append("<li><a href=\"/stats?playerId=").append(member.playerId()).append("\">")
                .append(Pages.escape(member.firstName() + " " + member.lastName())).append("</a>: ")
                .append(describe(summary)).append("</li>"));
        return Pages.page("Team statistics", null, body.append("</ul>").toString());
    }

    /** Handles the forms and returns the page to go to next. */
    String submit(User user, String path, Map<String, String> form) {
        switch (path) {
            case "/training" -> trainings.create(user, TeamPages.number(form, "teamId"), dateTime(form),
                    TeamPages.number(form, "duration"), TeamPages.number(form, "intensity"));
            case "/exercises" -> exercises.create(user, form.get("name"),
                    ExerciseCategory.valueOf(form.getOrDefault("category", "")),
                    TeamPages.number(form, "difficulty"), form.getOrDefault("description", ""));
            case "/exercises/delete" -> exercises.delete(user, TeamPages.number(form, "exerciseId"));
            case "/training/exercise" -> trainings.addExercise(user, TeamPages.number(form, "sessionId"),
                    TeamPages.number(form, "exerciseId"), TeamPages.number(form, "minutes"));
            case "/training/attendance" -> trainings.recordAttendance(user, TeamPages.number(form, "sessionId"),
                    TeamPages.number(form, "playerId"),
                    AttendanceStatus.valueOf(form.getOrDefault("status", "")));
            case "/training/stats" -> statistics.record(user, new PlayerStatistics(
                    TeamPages.number(form, "sessionId"), TeamPages.number(form, "playerId"), 0,
                    TeamPages.number(form, "serves"), TeamPages.number(form, "serveAces"),
                    TeamPages.number(form, "serveErrors"), TeamPages.number(form, "attacks"),
                    TeamPages.number(form, "attackKills"), TeamPages.number(form, "attackErrors"),
                    TeamPages.number(form, "blocks"), TeamPages.number(form, "digs")));
            default -> throw new IllegalArgumentException("Unknown action");
        }
        return form.containsKey("sessionId") ? "/training?id=" + TeamPages.number(form, "sessionId") : "/trainings";
    }

    private LocalDateTime dateTime(Map<String, String> form) {
        try {
            return LocalDateTime.parse(form.getOrDefault("startsAt", ""));
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Enter a valid date and time");
        }
    }

    private String describe(PerformanceSummary s) {
        return "serve " + percent(s.serveSuccess()) + " (efficiency " + percent(s.serveEfficiency())
                + "), attack " + percent(s.attackSuccess()) + " (efficiency " + percent(s.attackEfficiency())
                + "), blocks " + s.blocks() + ", digs " + s.digs();
    }

    private String percent(OptionalDouble value) {
        return value.isPresent() ? String.format("%.1f%%", value.getAsDouble()) : "-";
    }

    private String link(User user, TrainingSession session) {
        String team = teams.view(user, session.teamId()).name();
        return "<li><a href=\"/training?id=" + session.id() + "\">" + session.startsAt().format(DATE)
                + "</a> " + Pages.escape(team) + "</li>";
    }

    private String hidden(String name, int value) {
        return "<input type=\"hidden\" name=\"" + name + "\" value=\"" + value + "\">";
    }

    private String number(String name, String label, int value) {
        return "<label>" + label + " <input type=\"number\" min=\"0\" name=\"" + name + "\" value=\""
                + value + "\" required></label>";
    }

    private String select(String name, String label, Enum<?>[] values) {
        StringBuilder html = new StringBuilder("<label>" + label + " <select name=\"" + name + "\">");
        for (Enum<?> value : values) {
            html.append("<option>").append(value.name()).append("</option>");
        }
        return html.append("</select></label>").toString();
    }
}
