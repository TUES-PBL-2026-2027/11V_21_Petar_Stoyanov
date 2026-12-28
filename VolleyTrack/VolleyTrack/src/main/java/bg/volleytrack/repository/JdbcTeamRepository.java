package bg.volleytrack.repository;

import bg.volleytrack.database.ConnectionFactory;
import bg.volleytrack.model.*;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class JdbcTeamRepository implements TeamRepository {
    private static final String SELECT =
            "SELECT t.id, t.name, t.gender, t.age_group, t.level, t.active FROM teams t ";

    private final JdbcSupport jdbc;

    public JdbcTeamRepository(ConnectionFactory connections) {
        this.jdbc = new JdbcSupport(connections);
    }

    @Override
    public List<Team> findAll() {
        return jdbc.query(SELECT + "ORDER BY t.name", this::team);
    }

    @Override
    public Optional<Team> findById(int teamId) {
        return jdbc.query(SELECT + "WHERE t.id = ?", this::team, teamId).stream().findFirst();
    }

    @Override
    public List<Team> findByCoachUser(int userId) {
        return jdbc.query(SELECT + """
                JOIN team_coaches tc ON tc.team_id = t.id
                JOIN coaches c ON c.id = tc.coach_id
                WHERE c.user_id = ? AND (tc.assigned_until IS NULL OR tc.assigned_until > CURRENT_DATE)
                ORDER BY t.name""", this::team, userId);
    }

    @Override
    public List<Team> findByPlayerUser(int userId) {
        return jdbc.query(SELECT + """
                JOIN team_players tp ON tp.team_id = t.id
                JOIN players p ON p.id = tp.player_id
                WHERE p.user_id = ? AND tp.left_on IS NULL
                ORDER BY t.name""", this::team, userId);
    }

    @Override
    public void create(String name, Gender gender, AgeGroup ageGroup, Level level) {
        jdbc.update("INSERT INTO teams (name, gender, age_group, level) VALUES (?, ?, ?, ?)",
                "A team with this name already exists",
                name, gender.name(), ageGroup == null ? null : ageGroup.name(), level.name());
    }

    @Override
    public List<Coach> findCoaches() {
        return jdbc.query("SELECT id, user_id, first_name, last_name FROM coaches ORDER BY last_name",
                row -> new Coach(row.getInt("id"), row.getInt("user_id"),
                        row.getString("first_name"), row.getString("last_name")));
    }

    @Override
    public void assignCoach(int teamId, int coachId) {
        jdbc.update("""
                INSERT INTO team_coaches (team_id, coach_id) VALUES (?, ?)
                ON CONFLICT (team_id, coach_id) DO UPDATE SET assigned_until = NULL""",
                "The coach is already assigned", teamId, coachId);
    }

    @Override
    public List<TeamMember> findMembers(int teamId) {
        return jdbc.query("""
                SELECT p.id, p.first_name, p.last_name, p.date_of_birth, tp.position, tp.jersey_number
                FROM team_players tp JOIN players p ON p.id = tp.player_id
                WHERE tp.team_id = ? AND tp.left_on IS NULL
                ORDER BY tp.jersey_number""", row -> {
            String position = row.getString("position");
            return new TeamMember(row.getInt("id"), row.getString("first_name"),
                    row.getString("last_name"), row.getObject("date_of_birth", LocalDate.class),
                    position == null ? null : Position.valueOf(position), row.getInt("jersey_number"));
        }, teamId);
    }

    @Override
    public void addMember(int teamId, int playerId, Position position, int jerseyNumber) {
        // A returning player reuses the old row
        jdbc.update("""
                INSERT INTO team_players (team_id, player_id, position, jersey_number)
                VALUES (?, ?, ?, ?)
                ON CONFLICT (team_id, player_id) DO UPDATE SET position = EXCLUDED.position,
                    jersey_number = EXCLUDED.jersey_number, joined_on = CURRENT_DATE, left_on = NULL""",
                "This jersey number is taken",
                teamId, playerId, position == null ? null : position.name(), jerseyNumber);
    }

    @Override
    public void deactivate(int teamId) {
        jdbc.update("UPDATE teams SET active = FALSE WHERE id = ?", "Cannot deactivate the team", teamId);
    }

    @Override
    public void activate(int teamId) {
        jdbc.update("UPDATE teams SET active = TRUE WHERE id = ?", "Cannot activate the team", teamId);
    }

    @Override
    public void unassignCoach(int teamId, int coachId) {
        jdbc.update("UPDATE team_coaches SET assigned_until = CURRENT_DATE WHERE team_id = ? AND coach_id = ?",
                "Cannot remove the coach", teamId, coachId);
    }

    @Override
    public void updateMember(int teamId, int playerId, Position position, int jerseyNumber) {
        jdbc.update("UPDATE team_players SET position = ?, jersey_number = ? "
                        + "WHERE team_id = ? AND player_id = ? AND left_on IS NULL", "This jersey number is taken",
                position == null ? null : position.name(), jerseyNumber, teamId, playerId);
    }

    @Override
    public void removeMember(int teamId, int playerId) {
        jdbc.update("UPDATE team_players SET left_on = CURRENT_DATE WHERE team_id = ? AND player_id = ?",
                "Cannot remove the player", teamId, playerId);
    }

    private Team team(ResultSet row) throws SQLException {
        String ageGroup = row.getString("age_group");
        return new Team(row.getInt("id"), row.getString("name"),
                Gender.valueOf(row.getString("gender")),
                ageGroup == null ? null : AgeGroup.valueOf(ageGroup),
                Level.valueOf(row.getString("level")), row.getBoolean("active"));
    }
}
