package onon1101.lendingsystem.borrower.domain;

/**
 * 借閱者識別碼。
 */
@org.springframework.modulith.NamedInterface("contracts")
public record BorrowerId(long value) {

    public BorrowerId {
        if (value <= 0) {
            throw new IllegalArgumentException(
                    "Borrower ID must be positive."
            );
        }
    }

    public static BorrowerId of(long value) {
        return new BorrowerId(value);
    }
}
