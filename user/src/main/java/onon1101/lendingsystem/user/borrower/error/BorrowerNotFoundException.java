package onon1101.lendingsystem.user.borrower.error;

import java.security.GeneralSecurityException;

public final class BorrowerNotFoundException
        extends RuntimeException {

    public BorrowerNotFoundException() {
        super("Borrower was not found.");
    }
}
