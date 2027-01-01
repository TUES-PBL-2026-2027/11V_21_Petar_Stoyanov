package bg.volleytrack.web;

import bg.volleytrack.model.Gender;
import bg.volleytrack.model.User;
import bg.volleytrack.repository.DuplicateEmailException;
import bg.volleytrack.service.AuthenticationService;
import bg.volleytrack.service.ExerciseService;
import bg.volleytrack.service.PlayerService;
import bg.volleytrack.service.StatisticsService;
import bg.volleytrack.service.TrainingService;
import bg.volleytrack.service.TeamService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** A small web interface built on the HTTP server included in Java. */
public class WebServer {
    private static final int MAX_BODY_BYTES = 10_000;

    private final AuthenticationService authentication;
    private final Map<String, User> sessions = new ConcurrentHashMap<>();

    private final TeamPages teamPages;

    private final TrainingPages trainingPages;

    private final MatchPages matchPages;

    public WebServer(MatchPages matchPages, AuthenticationService authentication, TeamService teams, PlayerService players,
                     TrainingService trainings, ExerciseService exercises, StatisticsService statistics) {
        this.trainingPages = new TrainingPages(teams, players, trainings, exercises, statistics);
        this.matchPages = matchPages;
        this.authentication = authentication;
        this.teamPages = new TeamPages(teams, players);
    }

    /** Listens only on this computer. */
    public void start(int port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", port), 0);
        server.createContext("/", this::handle);
        server.start();
    }

    private void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            try {
                route(exchange);
            } catch (RuntimeException e) {
                e.printStackTrace();
                send(exchange, 500, Pages.login("Something went wrong. Check the IntelliJ console."));
            }
        }
    }

    private void route(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod();
        String token = token(exchange);
        User user = token == null ? null : sessions.get(token);

        if (path.startsWith("/match")) {
            matches(exchange, user, path);
            return;
        }
        switch (method + " " + path) {
            case "GET /" -> {
                if (user == null) {
                    redirect(exchange, "/login");
                } else {
                    send(exchange, 200, Pages.home(user, null));
                }
            }
            case "GET /login" -> send(exchange, 200, Pages.login(null));
            case "GET /register" -> send(exchange, 200, Pages.register(null));
            case "POST /login" -> login(exchange);
            case "POST /register" -> register(exchange);
            case "POST /coaches" -> createCoach(exchange, user);
            case "POST /logout" -> {
                if (token != null) {
                    sessions.remove(token);
                }
                redirect(exchange, "/login");
            }
            case "GET /teams", "GET /team", "GET /players", "POST /teams",
                 "POST /team/coach", "POST /team/player", "POST /team/remove", "POST /team/update", "POST /team/uncoach",
                 "POST /team/deactivate", "POST /team/activate", "GET /trainings", "GET /training", "GET /stats", "GET /teamstats",
                 "POST /training", "POST /exercises", "POST /exercises/delete", "POST /training/exercise",
                 "POST /training/attendance", "POST /training/stats" -> squads(exchange, user);
            default -> send(exchange, 404, Pages.login("Page not found"));
        }
    }

    private void matches(HttpExchange exchange, User user, String path) throws IOException {
        if (user == null) {
            redirect(exchange, "/login");
            return;
        }
        try {
            if (exchange.getRequestMethod().equals("POST")) {
                redirect(exchange, matchPages.submit(user, path, form(exchange)));
            } else {
                Map<String, String> query = new java.util.HashMap<>();
                for (String pair : String.valueOf(exchange.getRequestURI().getQuery()).split("&")) {
                    String[] parts = pair.split("=", 2);
                    query.put(parts[0], parts.length == 2 ? parts[1] : "");
                }
                send(exchange, 200, matchPages.page(user, path, query));
            }
        } catch (SecurityException | IllegalArgumentException e) {
            send(exchange, e instanceof SecurityException ? 403 : 400, Pages.page("Problem", e.getMessage(),
                    Pages.backLink(exchange.getRequestHeaders().getFirst("Referer"))));
        }
    }

    private void login(HttpExchange exchange) throws IOException {
        Map<String, String> form = form(exchange);
        var user = authentication.login(form.get("email"), form.get("password"));
        if (user.isEmpty()) {
            send(exchange, 401, Pages.login("Wrong email or password"));
            return;
        }
        String token = UUID.randomUUID().toString();
        sessions.put(token, user.get());
        exchange.getResponseHeaders().add("Set-Cookie",
                "session=" + token + "; HttpOnly; SameSite=Strict; Path=/");
        redirect(exchange, "/");
    }

    private void register(HttpExchange exchange) throws IOException {
        Map<String, String> form = form(exchange);
        try {
            authentication.registerPlayer(form.get("email"), form.get("password"),
                    form.get("firstName"), form.get("lastName"),
                    LocalDate.parse(form.getOrDefault("dateOfBirth", "")),
                    Gender.valueOf(form.getOrDefault("gender", "")));
            send(exchange, 200, Pages.login("Account created. You can log in now."));
        } catch (DateTimeParseException e) {
            send(exchange, 400, Pages.register("Enter a valid date of birth"));
        } catch (IllegalArgumentException | DuplicateEmailException e) {
            send(exchange, 400, Pages.register(e.getMessage()));
        }
    }

    private void createCoach(HttpExchange exchange, User user) throws IOException {
        if (user == null) {
            redirect(exchange, "/login");
            return;
        }
        Map<String, String> form = form(exchange);
        try {
            authentication.createCoach(user, form.get("email"), form.get("password"),
                    form.get("firstName"), form.get("lastName"));
            send(exchange, 200, Pages.home(user, "Coach created"));
        } catch (SecurityException e) {
            send(exchange, 403, Pages.home(user, e.getMessage()));
        } catch (IllegalArgumentException | DuplicateEmailException e) {
            send(exchange, 400, Pages.home(user, e.getMessage()));
        }
    }

    private void squads(HttpExchange exchange, User user) throws IOException {
        if (user == null) {
            redirect(exchange, "/login");
            return;
        }
        String path = exchange.getRequestURI().getPath();
        boolean post = exchange.getRequestMethod().equals("POST");
        Map<String, String> values = post ? form(exchange)
                : parse(exchange.getRequestURI().getRawQuery());
        try {
            if (!post) {
                String html = switch (path) {
                    case "/team" -> teamPages.team(user, TeamPages.number(values, "id"), null);
                    case "/players" -> teamPages.search(user, values);
                    case "/trainings" -> trainingPages.list(user);
                    case "/training" -> trainingPages.session(user, TeamPages.number(values, "id"));
                    case "/stats" -> trainingPages.playerStatistics(user, values);
                    case "/teamstats" -> trainingPages.teamStatistics(user, TeamPages.number(values, "teamId"));
                    default -> teamPages.list(user, values, null);
                };
                send(exchange, 200, html);
                return;
            }
            if (!path.startsWith("/team")) {
                redirect(exchange, trainingPages.submit(user, path, values));
                return;
            }
            switch (path) {
                case "/team/update" -> teamPages.updatePlayer(user, values);
                case "/team/uncoach" -> teamPages.removeCoach(user, values);
                case "/team/activate" -> teamPages.activateTeam(user, values);
                case "/team/deactivate" -> teamPages.deactivateTeam(user, values);
                case "/teams" -> teamPages.createTeam(user, values);
                case "/team/coach" -> teamPages.assignCoach(user, values);
                case "/team/player" -> teamPages.addPlayer(user, values);
                default -> teamPages.removePlayer(user, values);
            }
            redirect(exchange, path.equals("/teams") ? "/teams"
                    : "/team?id=" + TeamPages.number(values, "teamId"));
        } catch (SecurityException e) {
            send(exchange, 403, Pages.page("Not allowed", e.getMessage(),
                    Pages.backLink(exchange.getRequestHeaders().getFirst("Referer"))));
        } catch (IllegalArgumentException e) {
            send(exchange, 400, Pages.page("Problem", e.getMessage(),
                    Pages.backLink(exchange.getRequestHeaders().getFirst("Referer"))));
        }
    }

    private Map<String, String> form(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readNBytes(MAX_BODY_BYTES),
                StandardCharsets.UTF_8);
        return parse(body);
    }

    private Map<String, String> parse(String body) {
        Map<String, String> values = new HashMap<>();
        for (String pair : (body == null ? "" : body).split("&")) {
            String[] parts = pair.split("=", 2);
            if (parts.length == 2) {
                values.put(URLDecoder.decode(parts[0], StandardCharsets.UTF_8),
                        URLDecoder.decode(parts[1], StandardCharsets.UTF_8));
            }
        }
        return values;
    }

    private String token(HttpExchange exchange) {
        String cookies = exchange.getRequestHeaders().getFirst("Cookie");
        if (cookies == null) {
            return null;
        }
        for (String cookie : cookies.split(";")) {
            String[] parts = cookie.strip().split("=", 2);
            if (parts.length == 2 && parts[0].equals("session")) {
                return parts[1];
            }
        }
        return null;
    }

    private void redirect(HttpExchange exchange, String location) throws IOException {
        exchange.getResponseHeaders().set("Location", location);
        exchange.sendResponseHeaders(303, -1);
    }

    private void send(HttpExchange exchange, int status, String html) throws IOException {
        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }
}
