package onon1101.lendingsystem.borrower.domain;

/**
 * 借閱者顯示名稱。
 */
@org.springframework.modulith.NamedInterface("contracts")
public record BorrowerDisplayName(String value) {

    private static final int MAX_LENGTH = 100;

    public BorrowerDisplayName {
        if (value == null || value.isBlank()) {
            throw new BorrowerDomainException(
                    "Borrower display name must not be blank."
            );
        }

        value = value.strip();

        if (value.length() > MAX_LENGTH) {
            throw new BorrowerDomainException(
                    "Borrower display name must not exceed "
                    + MAX_LENGTH
                    + " characters."
            );
        }
    }

    public static BorrowerDisplayName of(String value) {
        return new BorrowerDisplayName(value);
    }
}
