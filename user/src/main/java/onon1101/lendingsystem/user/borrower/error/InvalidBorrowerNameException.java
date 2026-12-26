package onon1101.lendingsystem.user.borrower.error;

public final class InvalidBorrowerNameException
        extends RuntimeException {

    public InvalidBorrowerNameException(Throwable cause) {
        super("Borrower display name is invalid.", cause);
    }
}
