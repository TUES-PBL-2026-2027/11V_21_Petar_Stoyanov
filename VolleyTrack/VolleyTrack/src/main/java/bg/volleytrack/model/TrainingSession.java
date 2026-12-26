package bg.volleytrack.model;

import java.time.LocalDateTime;

public record TrainingSession(int id, int teamId, int coachId, LocalDateTime startsAt,
                              int durationMinutes, int intensity) {

    public TrainingSession {
        if (teamId <= 0 || coachId <= 0) {
            throw new IllegalArgumentException("A session needs a team and a coach");
        }
        if (startsAt == null) {
            throw new IllegalArgumentException("A session needs a start time");
        }
        if (durationMinutes <= 0) {
            throw new IllegalArgumentException("Duration must be positive");
        }
        if (intensity < 1 || intensity > 10) {
            throw new IllegalArgumentException("Intensity must be between 1 and 10");
        }
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private int id;
        private int teamId;
        private int coachId;
        private LocalDateTime startsAt;
        private int durationMinutes;
        private int intensity;

        public Builder id(int id) {
            this.id = id;
            return this;
        }

        public Builder teamId(int teamId) {
            this.teamId = teamId;
            return this;
        }

        public Builder coachId(int coachId) {
            this.coachId = coachId;
            return this;
        }

        public Builder startsAt(LocalDateTime startsAt) {
            this.startsAt = startsAt;
            return this;
        }

        public Builder durationMinutes(int durationMinutes) {
            this.durationMinutes = durationMinutes;
            return this;
        }

        public Builder intensity(int intensity) {
            this.intensity = intensity;
            return this;
        }

        public TrainingSession build() {
            return new TrainingSession(id, teamId, coachId, startsAt, durationMinutes, intensity);
        }
    }
}
