package onon1101.lendingsystem.infrastructure.security;

public final class InvalidExternalIdException extends IllegalArgumentException {

    public InvalidExternalIdException() {
        super("Invalid external ID");
    }

    public InvalidExternalIdException(Throwable cause) {
        super("Invalid external ID", cause);
    }
}
