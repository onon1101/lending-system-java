package onon1101.lendingsystem.order.domain;

public record LoanNote(String value) {
    private static final int MAX_LENGTH = 2000;
    public static final LoanNote EMPTY = new LoanNote("");

    public LoanNote {
        value = value == null ? "" : value.strip();
        if (value.length() > MAX_LENGTH) {
            throw ManualLoanDomainException.noteTooLong(MAX_LENGTH);
        }
    }

    public static LoanNote of(String value) {
        return value == null || value.isBlank() ? EMPTY : new LoanNote(value);
    }

    public static LoanNote empty() {
        return EMPTY;
    }

    public boolean isEmpty() {
        return value.isEmpty();
    }
}
