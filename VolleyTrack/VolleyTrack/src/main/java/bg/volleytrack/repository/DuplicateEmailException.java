package bg.volleytrack.repository;

public class DuplicateEmailException extends RuntimeException {
    public DuplicateEmailException() {
        super("This email is already registered");
    }
}
