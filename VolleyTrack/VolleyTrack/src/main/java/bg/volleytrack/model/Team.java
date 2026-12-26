package bg.volleytrack.model;

/** ageGroup is null for beginner squads without an age limit. */
public record Team(int id, String name, Gender gender, AgeGroup ageGroup,
                   Level level, boolean active) {
}
